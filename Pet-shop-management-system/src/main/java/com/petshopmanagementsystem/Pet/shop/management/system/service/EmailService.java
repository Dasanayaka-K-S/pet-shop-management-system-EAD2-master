package com.petshopmanagementsystem.Pet.shop.management.system.service;

import com.petshopmanagementsystem.Pet.shop.management.system.repo.ownerRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Owner;


import java.util.ArrayList;
import java.util.List;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private ownerRepo ownerRepo;

    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 2000; // 2 seconds
    private static final long EMAIL_DELAY_MS = 500; // 500ms between emails

    /**
     * Send email with retry logic
     */
    public void sendSimpleEmailWithRetry(String to, String subject, String text) throws Exception {
        int attempts = 0;
        Exception lastException = null;

        while (attempts < MAX_RETRIES) {
            try {
                attempts++;
                System.out.println("📧 Attempt " + attempts + " to send email to: " + to);

                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(to);
                message.setSubject(subject);
                message.setText(text);
                message.setFrom("noreply@petcare.com");

                mailSender.send(message);
                System.out.println("✅ Email sent successfully to: " + to);
                return; // Success!

            } catch (Exception e) {
                lastException = e;
                System.err.println("❌ Attempt " + attempts + " failed for " + to + ": " + e.getMessage());

                if (attempts < MAX_RETRIES) {
                    System.out.println("⏳ Waiting " + RETRY_DELAY_MS + "ms before retry...");
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
        }

        // All retries failed
        throw new Exception("Failed after " + MAX_RETRIES + " attempts: " + lastException.getMessage());
    }

    /**
     * Send HTML email with retry logic
     */
    public void sendHtmlEmailWithRetry(String to, String subject, String htmlContent) throws Exception {
        int attempts = 0;
        Exception lastException = null;

        while (attempts < MAX_RETRIES) {
            try {
                attempts++;
                System.out.println("📧 Attempt " + attempts + " to send HTML email to: " + to);

                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlContent, true);
                helper.setFrom("noreply@petcare.com");

                mailSender.send(message);
                System.out.println("✅ HTML email sent successfully to: " + to);
                return; // Success!

            } catch (Exception e) {
                lastException = e;
                System.err.println("❌ Attempt " + attempts + " failed for " + to + ": " + e.getMessage());

                if (attempts < MAX_RETRIES) {
                    System.out.println("⏳ Waiting " + RETRY_DELAY_MS + "ms before retry...");
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
        }

        throw new Exception("Failed after " + MAX_RETRIES + " attempts: " + lastException.getMessage());
    }

    /**
     * Send email to all pet owners with improved error handling
     */
    public EmailResult sendBulkEmailToOwners(String subject, String message, boolean isHtml) {
        List<Owner> owners = ownerRepo.findAll();

        if (owners.isEmpty()) {
            throw new RuntimeException("No owners found in the system");
        }

        EmailResult result = new EmailResult();
        result.setTotalRecipients(owners.size());

        System.out.println("\n===========================================");
        System.out.println("📧 Starting bulk email to " + owners.size() + " owners");
        System.out.println("===========================================\n");

        for (Owner owner : owners) {
            try {
                // Skip owners without email
                if (owner.getOwner_email() == null || owner.getOwner_email().trim().isEmpty()) {
                    result.addSkipped(owner.getOwner_name(), "No email address");
                    System.out.println("⏭️ Skipped " + owner.getOwner_name() + ": No email");
                    continue;
                }

                // Validate email format
                if (!isValidEmail(owner.getOwner_email())) {
                    result.addSkipped(owner.getOwner_email(), "Invalid email format");
                    System.out.println("⏭️ Skipped " + owner.getOwner_email() + ": Invalid format");
                    continue;
                }

                // Send email with retry
                try {
                    if (isHtml) {
                        sendHtmlEmailWithRetry(owner.getOwner_email(), subject, message);
                    } else {
                        sendSimpleEmailWithRetry(owner.getOwner_email(), subject, message);
                    }

                    result.addSuccess(owner.getOwner_email());

                    // Delay between emails to avoid overwhelming server
                    Thread.sleep(EMAIL_DELAY_MS);

                } catch (Exception e) {
                    result.addFailed(owner.getOwner_email(), e.getMessage());
                }

            } catch (Exception e) {
                result.addFailed(owner.getOwner_email(), "Unexpected error: " + e.getMessage());
            }
        }

        System.out.println("\n===========================================");
        System.out.println("✅ Bulk email completed!");
        System.out.println("📊 Results: " + result.getSuccessCount() + " sent, " +
                result.getFailedCount() + " failed, " +
                result.getSkippedCount() + " skipped");
        System.out.println("===========================================\n");

        return result;
    }

    /**
     * Send email to specific owner IDs with retry
     */
    public EmailResult sendEmailToSpecificOwners(List<Integer> ownerIds, String subject,
                                                 String message, boolean isHtml) {
        EmailResult result = new EmailResult();
        result.setTotalRecipients(ownerIds.size());

        for (Integer ownerId : ownerIds) {
            try {
                Owner owner = ownerRepo.findById(ownerId).orElse(null);

                if (owner == null) {
                    result.addSkipped(String.valueOf(ownerId), "Owner not found");
                    continue;
                }

                if (owner.getOwner_email() == null || owner.getOwner_email().trim().isEmpty()) {
                    result.addSkipped(owner.getOwner_name(), "No email address");
                    continue;
                }

                if (!isValidEmail(owner.getOwner_email())) {
                    result.addSkipped(owner.getOwner_email(), "Invalid email format");
                    continue;
                }

                try {
                    if (isHtml) {
                        sendHtmlEmailWithRetry(owner.getOwner_email(), subject, message);
                    } else {
                        sendSimpleEmailWithRetry(owner.getOwner_email(), subject, message);
                    }

                    result.addSuccess(owner.getOwner_email());
                    Thread.sleep(EMAIL_DELAY_MS);

                } catch (Exception e) {
                    result.addFailed(owner.getOwner_email(), e.getMessage());
                }

            } catch (Exception e) {
                result.addFailed(String.valueOf(ownerId), e.getMessage());
            }
        }

        return result;
    }

    /**
     * Validate email format
     */
    private boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(emailRegex);
    }

    /**
     * Create HTML email template
     */
    public String createHtmlTemplate(String title, String content) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; }" +
                ".container { max-width: 600px; margin: 0 auto; padding: 0; }" +
                ".header { background: linear-gradient(135deg, #667eea, #764ba2); color: white; padding: 30px; text-align: center; border-radius: 10px 10px 0 0; }" +
                ".content { background: #f9fafb; padding: 30px; border-radius: 0 0 10px 10px; }" +
                ".footer { text-align: center; margin-top: 20px; color: #6b7280; font-size: 12px; padding: 20px; }" +
                "h1 { margin: 0; font-size: 24px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h1>🐾 " + title + "</h1>" +
                "</div>" +
                "<div class='content'>" +
                content +
                "</div>" +
                "<div class='footer'>" +
                "<p>This email was sent from Pet Care Management System</p>" +
                "<p>© 2025 Pet Care. All rights reserved.</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }

    /**
     * Email result tracking class
     */
    public static class EmailResult {
        private int totalRecipients;
        private List<String> successEmails = new ArrayList<>();
        private List<FailedEmail> failedEmails = new ArrayList<>();
        private List<FailedEmail> skippedEmails = new ArrayList<>();

        public void addSuccess(String email) {
            successEmails.add(email);
        }

        public void addFailed(String email, String reason) {
            failedEmails.add(new FailedEmail(email, reason));
        }

        public void addSkipped(String identifier, String reason) {
            skippedEmails.add(new FailedEmail(identifier, reason));
        }

        public int getSuccessCount() {
            return successEmails.size();
        }

        public int getFailedCount() {
            return failedEmails.size();
        }

        public int getSkippedCount() {
            return skippedEmails.size();
        }

        // Getters and Setters
        public int getTotalRecipients() {
            return totalRecipients;
        }

        public void setTotalRecipients(int totalRecipients) {
            this.totalRecipients = totalRecipients;
        }

        public List<String> getSuccessEmails() {
            return successEmails;
        }

        public List<FailedEmail> getFailedEmails() {
            return failedEmails;
        }

        public List<FailedEmail> getSkippedEmails() {
            return skippedEmails;
        }

        public static class FailedEmail {
            private String email;
            private String reason;

            public FailedEmail(String email, String reason) {
                this.email = email;
                this.reason = reason;
            }

            public String getEmail() {
                return email;
            }

            public String getReason() {
                return reason;
            }
        }
    }
}