package com.petshopmanagementsystem.Pet.shop.management.system.controller;

import com.petshopmanagementsystem.Pet.shop.management.system.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/app")
@CrossOrigin(origins = "http://localhost:3000")
public class EmailController {

    @Autowired
    private EmailService emailService;

    /**
     * Send bulk email to all owners
     */
    @PostMapping("/sendBulkEmail")
    public ResponseEntity<?> sendBulkEmail(@RequestBody Map<String, Object> request) {
        try {
            String subject = (String) request.get("subject");
            String message = (String) request.get("message");
            Boolean html = (Boolean) request.get("html");

            if (subject == null || subject.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Subject is required"
                ));
            }

            if (message == null || message.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Message is required"
                ));
            }

            // Use existing EmailService method
            EmailService.EmailResult result = emailService.sendBulkEmailToOwners(
                    subject,
                    message,
                    html != null && html
            );

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("totalRecipients", result.getTotalRecipients());
            response.put("successCount", result.getSuccessCount());
            response.put("failedCount", result.getFailedCount());
            response.put("skippedCount", result.getSkippedCount());
            response.put("successEmails", result.getSuccessEmails());

            // Convert failed emails to expected format
            List<Map<String, String>> failedEmailsList = new ArrayList<>();
            for (EmailService.EmailResult.FailedEmail failed : result.getFailedEmails()) {
                Map<String, String> failedMap = new HashMap<>();
                failedMap.put("email", failed.getEmail());
                failedMap.put("reason", failed.getReason());
                failedEmailsList.add(failedMap);
            }
            response.put("failedEmails", failedEmailsList);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "message", "Failed to send emails: " + e.getMessage()
            ));
        }
    }

    /**
     * ✅ NEW: Send email to selected owners only (by email addresses)
     */
    @PostMapping("/sendBulkEmailToSelected")
    public ResponseEntity<?> sendBulkEmailToSelected(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<String> emails = (List<String>) request.get("emails");
            String subject = (String) request.get("subject");
            String message = (String) request.get("message");
            Boolean html = (Boolean) request.get("html");

            if (emails == null || emails.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "No email addresses provided"
                ));
            }

            if (subject == null || subject.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Subject is required"
                ));
            }

            if (message == null || message.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Message is required"
                ));
            }

            int successCount = 0;
            int failedCount = 0;
            List<String> successEmails = new ArrayList<>();
            List<Map<String, String>> failedEmails = new ArrayList<>();

            boolean isHtml = html != null && html;

            System.out.println("\n===========================================");
            System.out.println("📧 Sending emails to " + emails.size() + " selected recipients");
            System.out.println("===========================================\n");

            for (String email : emails) {
                try {
                    // ✅ Use your existing retry methods
                    if (isHtml) {
                        emailService.sendHtmlEmailWithRetry(email, subject, message);
                    } else {
                        emailService.sendSimpleEmailWithRetry(email, subject, message);
                    }

                    successCount++;
                    successEmails.add(email);
                    System.out.println("✅ Sent to: " + email);

                    // Small delay between emails
                    Thread.sleep(500);

                } catch (Exception e) {
                    failedCount++;
                    Map<String, String> failedEmail = new HashMap<>();
                    failedEmail.put("email", email);
                    failedEmail.put("reason", e.getMessage());
                    failedEmails.add(failedEmail);
                    System.err.println("❌ Failed to send to " + email + ": " + e.getMessage());
                }
            }

            System.out.println("\n===========================================");
            System.out.println("✅ Completed! Success: " + successCount + ", Failed: " + failedCount);
            System.out.println("===========================================\n");

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("totalRecipients", emails.size());
            response.put("successCount", successCount);
            response.put("failedCount", failedCount);
            response.put("skippedCount", 0);
            response.put("successEmails", successEmails);
            response.put("failedEmails", failedEmails);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "message", "Failed to send emails: " + e.getMessage()
            ));
        }
    }

    /**
     * Send test email to specific address
     */
    @PostMapping("/sendTestEmail")
    public ResponseEntity<?> sendTestEmail(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");

            if (email == null || email.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Email address is required"
                ));
            }

            String subject = "🧪 Test Email from Pet Care Management";
            String message = emailService.createHtmlTemplate(
                    "Test Email",
                    "<p>This is a test email from your Pet Care Management System.</p>" +
                            "<p>If you received this, your email configuration is working correctly! ✅</p>" +
                            "<p><strong>System Time:</strong> " + new Date() + "</p>"
            );

            emailService.sendHtmlEmailWithRetry(email, subject, message);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Test email sent successfully to " + email
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "message", "Failed to send test email: " + e.getMessage()
            ));
        }
    }

    /**
     * Get email statistics
     */
    @GetMapping("/emailStats")
    public ResponseEntity<?> getEmailStats() {
        try {
            // You can implement this to track email statistics
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalOwners", 0);
            stats.put("ownersWithEmail", 0);
            stats.put("emailsSentToday", 0);

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }
}