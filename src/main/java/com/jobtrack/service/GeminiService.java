package com.jobtrack.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtrack.model.JobApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${jobtrack.api.gemini.api-key:YOUR_GEMINI_API_KEY}")
    private String apiKey;

    @Value("${jobtrack.api.gemini.model:gemini-1.5-flash}")
    private String model;

    @Value("${jobtrack.api.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}")
    private String baseUrl;

    public static class GeneratedTask {
        public int dayNumber;
        public String title;
        public String category; // TECHNICAL, APTITUDE, PROJECT, BEHAVIORAL, PRACTICE
        public String priority; // HIGH, MEDIUM, LOW

        public GeneratedTask() {}
        public GeneratedTask(int dayNumber, String title, String category, String priority) {
            this.dayNumber = dayNumber;
            this.title = title;
            this.category = category;
            this.priority = priority;
        }
    }

    public static class GeneratedPlan {
        public String summary;
        public List<String> focusAreas = new ArrayList<>();
        public List<GeneratedTask> tasks = new ArrayList<>();

        public GeneratedPlan() {}
    }

    public GeneratedPlan generatePrepPlan(JobApplication app) {
        boolean hasKey = apiKey != null && !apiKey.trim().isEmpty() && !"YOUR_GEMINI_API_KEY".equals(apiKey.trim());

        if (!hasKey) {
            logger.info("Gemini API key unconfigured. Generating fallback structured roadmap.");
            return generateFallbackPlan(app);
        }

        // Try primary model, then fallback models if 404
        List<String> modelsToTry = List.of(model.trim(), "gemini-1.5-flash", "gemini-2.0-flash", "gemini-1.5-pro");

        for (String currentModel : modelsToTry) {
            try {
                logger.info("Calling Google Gemini API model [{}] for job role [{}] at [{}]", currentModel, app.getTitle(), app.getCompany());
                
                String promptText = buildPrompt(app);

                String jsonPayload = String.format(
                    "{" +
                    "\"contents\":[{\"parts\":[{\"text\":\"%s\"}]}]" +
                    ",\"generationConfig\":{\"response_mime_type\":\"application/json\"}" +
                    "}",
                    escapeJson(promptText)
                );

                String requestUrl = String.format("%s/models/%s:generateContent?key=%s", baseUrl.trim(), currentModel, apiKey.trim());

                HttpClient client = createHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(requestUrl))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    logger.info("Google Gemini API ({}) response received successfully (Status {})", currentModel, response.statusCode());
                    return parseGeminiResponse(response.body(), app);
                } else if (response.statusCode() == 404) {
                    logger.warn("Model [{}] returned 404, attempting next model in fallback list...", currentModel);
                    continue;
                } else {
                    logger.error("Gemini API error for model [{}] (Status {}): {}", currentModel, response.statusCode(), response.body());
                    break;
                }
            } catch (Exception e) {
                logger.error("Error communicating with Gemini API model [{}]: {}", currentModel, e.getMessage());
            }
        }

        logger.info("Gemini API call could not complete with available models. Using structured offline roadmap.");
        return generateFallbackPlan(app);
    }

    private HttpClient createHttpClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());

            return HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
        } catch (Exception e) {
            return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        }
    }

    private String buildPrompt(JobApplication app) {
        LocalDate today = LocalDate.now();
        int daysAvailable = 5; // Default 5-day plan

        if (app.getAssessmentDate() != null) {
            long diff = ChronoUnit.DAYS.between(today, app.getAssessmentDate());
            if (diff > 0 && diff <= 14) {
                daysAvailable = (int) diff;
            }
        } else if (app.getInterviewDate() != null) {
            long diff = ChronoUnit.DAYS.between(today, app.getInterviewDate());
            if (diff > 0 && diff <= 14) {
                daysAvailable = (int) diff;
            }
        }

        return String.format(
            "You are an expert technical interview and placement preparation coach. " +
            "Create a structured %d-day preparation plan for the candidate applying for: " +
            "Role: %s, Company: %s, Location: %s, Assessment Date: %s, Interview Date: %s, Notes: %s. " +
            "Return ONLY a valid JSON object with the exact format: " +
            "{" +
            "\"summary\":\"Overview text of the plan\"," +
            "\"focusAreas\":[\"Area 1\",\"Area 2\"]," +
            "\"tasks\":[" +
            "{\"dayNumber\":1,\"title\":\"Task title\",\"category\":\"TECHNICAL\",\"priority\":\"HIGH\"}" +
            "]" +
            "}. Categories must be one of: TECHNICAL, APTITUDE, PROJECT, BEHAVIORAL, PRACTICE.",
            daysAvailable,
            app.getTitle() != null ? app.getTitle() : "Software Engineer",
            app.getCompany() != null ? app.getCompany() : "Target Company",
            app.getLocation() != null ? app.getLocation() : "India",
            app.getAssessmentDate() != null ? app.getAssessmentDate().toString() : "Not scheduled",
            app.getInterviewDate() != null ? app.getInterviewDate().toString() : "Not scheduled",
            app.getNotes() != null ? app.getNotes() : "N/A"
        );
    }

    private GeneratedPlan parseGeminiResponse(String responseBody, JobApplication app) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode textNode = root.path("candidates").get(0).path("content").path("parts").get(0).path("text");
            String rawJson = textNode.asText();

            JsonNode planJson = objectMapper.readTree(rawJson);
            GeneratedPlan plan = new GeneratedPlan();
            plan.summary = planJson.path("summary").asText("Tailored AI preparation roadmap.");

            if (planJson.has("focusAreas") && planJson.get("focusAreas").isArray()) {
                for (JsonNode area : planJson.get("focusAreas")) {
                    plan.focusAreas.add(area.asText());
                }
            }

            if (planJson.has("tasks") && planJson.get("tasks").isArray()) {
                for (JsonNode t : planJson.get("tasks")) {
                    GeneratedTask task = new GeneratedTask();
                    task.dayNumber = t.path("dayNumber").asInt(1);
                    task.title = t.path("title").asText("Review core technical concepts");
                    task.category = t.path("category").asText("TECHNICAL");
                    task.priority = t.path("priority").asText("HIGH");
                    plan.tasks.add(task);
                }
            }

            if (plan.tasks.isEmpty()) {
                return generateFallbackPlan(app);
            }

            return plan;
        } catch (Exception e) {
            logger.error("Error parsing Gemini JSON output: {}", e.getMessage());
            return generateFallbackPlan(app);
        }
    }

    private GeneratedPlan generateFallbackPlan(JobApplication app) {
        GeneratedPlan plan = new GeneratedPlan();
        String role = app.getTitle() != null ? app.getTitle() : "Software Developer";
        String company = app.getCompany() != null ? app.getCompany() : "Target Company";

        plan.summary = String.format("Structured 5-day preparation roadmap for %s at %s focusing on core Data Structures, SQL queries, role fundamentals, and mock interviews.", role, company);
        plan.focusAreas = List.of("Core Data Structures & Algorithms", "SQL & Database Design", "Company Specific Placement Patterns", "System Concepts & OOP", "Behavioral & HR Prep");

        plan.tasks.add(new GeneratedTask(1, "Revise Object-Oriented Programming (OOP) principles and Memory Management", "TECHNICAL", "HIGH"));
        plan.tasks.add(new GeneratedTask(1, "Practice 5 Array & String DSA coding problems", "PRACTICE", "HIGH"));
        plan.tasks.add(new GeneratedTask(2, "Review SQL JOINs, Indexing, and Group By queries", "TECHNICAL", "HIGH"));
        plan.tasks.add(new GeneratedTask(2, "Solve 3 SQL query challenges on LeetCode/HackerRank", "PRACTICE", "MEDIUM"));
        plan.tasks.add(new GeneratedTask(3, "Study company-specific past placement questions for " + company, "APTITUDE", "HIGH"));
        plan.tasks.add(new GeneratedTask(3, "Revise core Operating System & Networking concepts", "TECHNICAL", "MEDIUM"));
        plan.tasks.add(new GeneratedTask(4, "Prepare project architecture explanations for resume projects", "PROJECT", "HIGH"));
        plan.tasks.add(new GeneratedTask(4, "Practice STAR method responses for Behavioral/HR questions", "BEHAVIORAL", "MEDIUM"));
        plan.tasks.add(new GeneratedTask(5, "Conduct a 45-minute timed Mock Coding Assessment", "PRACTICE", "HIGH"));
        plan.tasks.add(new GeneratedTask(5, "Final review of formula sheets and common interview traps", "TECHNICAL", "HIGH"));

        return plan;
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }
}
