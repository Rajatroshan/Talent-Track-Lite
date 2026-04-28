package talenttrack.shared.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;

import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.EmailStatus;
import talenttrack.shared.repository.EmailNotificationLogRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for sending and managing email notifications.
 * Provides async email sending, template rendering, logging, and retry logic.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final EmailNotificationLogRepository emailNotificationLogRepository;

    @Value("${app.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${app.email.from:noreply@talenttrack.com}")
    private String emailFrom;

    @Value("${app.email.from-name:TalentTrack}")
    private String emailFromName;

    @Value("${app.email.throttle-duration-ms:1000}")
    private long throttleDurationMs;

    /**
     * Send an email notification. Can be synchronous or asynchronous based on EmailRequest configuration.
     *
     * @param emailRequest The email request containing recipient and content details
     * @return The saved EmailNotificationLog entry
     */
    public EmailNotificationLog sendEmail(EmailRequest emailRequest) {
        if (!emailEnabled) {
            logger.warn("[EmailService] Email sending is disabled");
            return null;
        }

        if (emailRequest.isAsync()) {
            sendEmailAsync(emailRequest);
            return createPendingLog(emailRequest);
        } else {
            return sendEmailSync(emailRequest);
        }
    }

    /**
     * Send email synchronously (blocking call).
     */
    @Transactional
    public EmailNotificationLog sendEmailSync(EmailRequest emailRequest) {
        logger.info("[EmailService] Sending email synchronously to: {}", emailRequest.getRecipientEmail());

        // Check for deduplication
        if (shouldSkipDuplicateEmail(emailRequest)) {
            logger.info("[EmailService] Skipping duplicate email to: {} of type: {}", 
                    emailRequest.getRecipientEmail(), emailRequest.getNotificationType());
            return createSkippedLog(emailRequest);
        }

        EmailNotificationLog log = createLog(emailRequest);

        try {
            String emailContent = emailRequest.getBody();

            // If template is provided, render it
            if (emailRequest.getTemplateName() != null && !emailRequest.getTemplateName().isEmpty()) {
                emailContent = renderTemplate(emailRequest.getTemplateName(), emailRequest.getTemplateVariables());
            }

            // Send the email
            sendMimeEmail(emailRequest.getRecipientEmail(), emailRequest.getSubject(), emailContent, true);

            // Mark as sent
            log.markAsSent();
            logger.info("[EmailService] Email sent successfully to: {} - Type: {}", 
                    emailRequest.getRecipientEmail(), emailRequest.getNotificationType());

        } catch (Exception e) {
            log.markAsFailed(e.getMessage());
            logger.error("[EmailService] Failed to send email to: {} - Error: {}", 
                    emailRequest.getRecipientEmail(), e.getMessage(), e);
        }

        return emailNotificationLogRepository.save(log);
    }

    /**
     * Send email asynchronously (non-blocking call).
     * This method is marked with @Async to run in a separate thread pool.
     */
    @Async
    public void sendEmailAsync(EmailRequest emailRequest) {
        logger.debug("[EmailService] Queuing email for async sending to: {}", emailRequest.getRecipientEmail());
        
        // Small delay to respect throttling
        throttleIfNeeded();
        
        try {
            sendEmailSync(emailRequest);
        } catch (Exception e) {
            logger.error("[EmailService] Async email sending failed for: {}", emailRequest.getRecipientEmail(), e);
        }
    }

    /**
     * Retry sending failed emails.
     * Called periodically or manually to retry emails that failed.
     */
    @Async
    public void retryFailedEmails() {
        logger.info("[EmailService] Starting retry of failed emails");

        List<EmailNotificationLog> failedEmails = emailNotificationLogRepository.findRetryableFailedEmails();
        logger.info("[EmailService] Found {} emails to retry", failedEmails.size());

        for (EmailNotificationLog log : failedEmails) {
            try {
                logger.debug("[EmailService] Retrying email: {}", log.getId());
                log.recordRetryAttempt();

                // Reconstruct and send email
                String emailContent = log.getEmailContent();
                if (emailContent == null || emailContent.isEmpty()) {
                    logger.warn("[EmailService] Email content is empty for log: {}", log.getId());
                    log.markAsFailed("Email content is empty");
                } else {
                    sendMimeEmail(log.getRecipientEmail(), log.getEmailSubject(), emailContent, true);
                    log.markAsSent();
                    logger.info("[EmailService] Successfully retried email: {}", log.getId());
                }
            } catch (Exception e) {
                logger.error("[EmailService] Failed to retry email {}: {}", log.getId(), e.getMessage());
                log.markAsFailed(e.getMessage());
            }

            emailNotificationLogRepository.save(log);
        }

        logger.info("[EmailService] Email retry process completed");
    }

    /**
     * Render an email template using Thymeleaf.
     *
     * @param templateName Name of the template file (without .html extension)
     * @param variables Variables to be used in template
     * @return Rendered HTML content
     */
    public String renderTemplate(String templateName, java.util.Map<String, Object> variables) {
        try {
            logger.debug("[EmailService] Rendering template: {}", templateName);

            Context context = new Context();
            if (variables != null) {
                context.setVariables(variables);
            }

            // Add common variables
            context.setVariable("supportEmail", getSupportEmail());
            context.setVariable("appName", emailFromName);

            String template = "email/" + templateName;
            return templateEngine.process(template, context);

        } catch (Exception e) {
            logger.error("[EmailService] Failed to render template: {} - {}", templateName, e.getMessage());
            throw new RuntimeException("Template rendering failed: " + templateName, e);
        }
    }

    /**
     * Send a MIME email (HTML and plain text support).
     */
    private void sendMimeEmail(String to, String subject, String htmlContent, boolean isHtml)
            throws MessagingException, java.io.UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(emailFrom, emailFromName);
        helper.setTo(to);
        helper.setSubject(subject);

        if (isHtml) {
            helper.setText(stripHtmlToPlainText(htmlContent), htmlContent);
        } else {
            helper.setText(htmlContent, false);
        }

        mailSender.send(message);
    }

    /**
     * Check if we should skip sending this email (deduplication).
     * Avoids sending duplicate emails within a specific time window.
     */
    private boolean shouldSkipDuplicateEmail(EmailRequest emailRequest) {
        if (emailRequest.getNotificationType() == null) {
            return false;
        }

        // Check if a recent email of this type was sent
        LocalDateTime since = LocalDateTime.now().minusMinutes(5); // 5-minute window
        return emailNotificationLogRepository.existsRecentNotification(
                emailRequest.getRecipientEmail(),
                emailRequest.getNotificationType(),
                since
        );
    }

    /**
     * Create a log entry for an email request (initial state: PENDING).
     */
    private EmailNotificationLog createLog(EmailRequest emailRequest) {
        return EmailNotificationLog.builder()
                .notificationType(emailRequest.getNotificationType())
                .recipientEmail(emailRequest.getRecipientEmail())
                .recipientName(emailRequest.getRecipientName() != null ? emailRequest.getRecipientName() : "")
                .emailSubject(emailRequest.getSubject())
                .emailContent(emailRequest.getBody())
                .emailStatus(EmailStatus.PENDING)
                .relatedEntityRef(emailRequest.getRelatedEntityRef())
                .retryCount(0)
                .maxRetries(3)
                .build();
    }

    /**
     * Create a pending log entry for async emails.
     */
    private EmailNotificationLog createPendingLog(EmailRequest emailRequest) {
        EmailNotificationLog log = createLog(emailRequest);
        return emailNotificationLogRepository.save(log);
    }

    /**
     * Create a skipped log entry (for duplicate emails).
     */
    private EmailNotificationLog createSkippedLog(EmailRequest emailRequest) {
        EmailNotificationLog log = createLog(emailRequest);
        log.setEmailStatus(EmailStatus.BOUNCED);
        log.setErrorMessage("Email skipped due to duplicate (same type within throttle window)");
        return emailNotificationLogRepository.save(log);
    }

    /**
     * Apply throttling to prevent email flooding.
     */
    private void throttleIfNeeded() {
        try {
            if (throttleDurationMs > 0) {
                Thread.sleep(throttleDurationMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("[EmailService] Throttle interrupted");
        }
    }

    /**
     * Convert HTML content to plain text for email fallback.
     */
    private String stripHtmlToPlainText(String html) {
        if (html == null) return "";
        return html.replaceAll("<[^>]*>", "")
                .replaceAll("&nbsp;", " ")
                .replaceAll("&lt;", "<")
                .replaceAll("&gt;", ">")
                .replaceAll("&amp;", "&")
                .trim();
    }

    /**
     * Get support email address.
     */
    @Value("${app.email.support-email:support@talenttrack.com}")
    private String supportEmailValue;

    private String getSupportEmail() {
        return supportEmailValue;
    }

    // ── Admin / Reporting Methods ────────────────────────────

    /**
     * Get email statistics.
     */
    @Transactional(readOnly = true)
    public java.util.Map<String, Long> getEmailStatistics() {
        java.util.Map<String, Long> stats = new java.util.HashMap<>();
        stats.put("total_sent", emailNotificationLogRepository.countByEmailStatus(EmailStatus.SENT));
        stats.put("total_failed", emailNotificationLogRepository.countByEmailStatus(EmailStatus.FAILED));
        stats.put("total_pending", emailNotificationLogRepository.countByEmailStatus(EmailStatus.PENDING));
        return stats;
    }

    /**
     * Get all email logs for a recipient.
     */
    @Transactional(readOnly = true)
    public List<EmailNotificationLog> getEmailLogsForRecipient(String email) {
        return emailNotificationLogRepository.findByRecipientEmail(email);
    }

    /**
     * Get failed emails for a recipient.
     */
    @Transactional(readOnly = true)
    public List<EmailNotificationLog> getFailedEmailsForRecipient(String email) {
        return emailNotificationLogRepository.findByRecipientEmailAndEmailStatus(email, EmailStatus.FAILED, 
                org.springframework.data.domain.PageRequest.of(0, 100)).getContent();
    }
}
