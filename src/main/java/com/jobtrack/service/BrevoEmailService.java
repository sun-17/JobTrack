package com.jobtrack.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class BrevoEmailService implements EmailService {

    private static final Logger logger = LoggerFactory.getLogger(BrevoEmailService.class);

    @Value("${jobtrack.email.brevo.api-key:YOUR_BREVO_API_KEY}")
    private String apiKey;

    @Value("${jobtrack.email.brevo.sender-email:noreply@jobtrack.com}")
    private String senderEmail;

    @Value("${jobtrack.email.brevo.sender-name:JobTrack Security}")
    private String senderName;

    @Value("${server.port:8080}")
    private String serverPort;

    @Override
    public boolean sendPasswordResetEmail(String recipientEmail, String recipientName, String resetToken) {
        boolean hasBrevoKey = apiKey != null && !apiKey.trim().isEmpty() && !"YOUR_BREVO_API_KEY".equals(apiKey.trim());

        if (!hasBrevoKey) {
            logger.info("Brevo API key unconfigured. Password reset token created internally (Email provider in placeholder mode).");
            return false;
        }

        String resetUrl = String.format("http://localhost:%s/?token=%s", serverPort, resetToken);
        String nameStr = (recipientName == null || recipientName.trim().isEmpty()) ? "User" : recipientName.trim();

        String htmlContent = String.format(
            "<html><body style='font-family: Arial, sans-serif; color: #333;'>" +
            "<h2>JobTrack Password Reset</h2>" +
            "<p>Hello %s,</p>" +
            "<p>We received a request to reset your JobTrack account password.</p>" +
            "<p><a href='%s' style='display: inline-block; padding: 10px 20px; color: #fff; background-color: #6366f1; text-decoration: none; border-radius: 5px; font-weight: bold;'>Reset Your Password</a></p>" +
            "<p>If the button above does not work, copy and paste this link into your browser:</p>" +
            "<p><a href='%s'>%s</a></p>" +
            "<p>This single-use link expires in 1 hour.</p>" +
            "<p>If you did not request a password reset, you can safely ignore this email.</p>" +
            "</body></html>",
            nameStr, resetUrl, resetUrl, resetUrl
        );

        String jsonPayload = String.format(
            "{" +
            "\"sender\":{\"name\":\"%s\",\"email\":\"%s\"}," +
            "\"to\":[{\"email\":\"%s\",\"name\":\"%s\"}]," +
            "\"subject\":\"Reset Your JobTrack Password\"," +
            "\"htmlContent\":\"%s\"" +
            "}",
            escapeJson(senderName), escapeJson(senderEmail),
            escapeJson(recipientEmail), escapeJson(nameStr),
            escapeJson(htmlContent)
        );

        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .header("api-key", apiKey.trim())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            logger.info("Dispatching transactional password reset email via Brevo API v3 to [{}]", recipientEmail);
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                logger.info("Successfully delivered password reset email via Brevo API. Status: {}", response.statusCode());
                return true;
            } else {
                logger.error("Brevo API responded with status {}: {}", response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            logger.error("Error connecting to Brevo API: {}", e.getMessage());
            return false;
        }
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }
}
