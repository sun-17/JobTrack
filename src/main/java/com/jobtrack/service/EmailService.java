package com.jobtrack.service;

public interface EmailService {
    /**
     * Sends a password reset email to the recipient.
     *
     * @param recipientEmail Target email address
     * @param recipientName  Target user name
     * @param resetToken     Single-use secure token
     * @return true if email delivery succeeded, false if unconfigured or failed
     */
    boolean sendPasswordResetEmail(String recipientEmail, String recipientName, String resetToken);
}
