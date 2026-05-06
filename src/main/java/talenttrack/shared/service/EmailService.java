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

    @Transactional
    public EmailNotificationLog sendEmailSync(EmailRequest emailRequest) {
        logger.info("[EmailService] Sending email synchronously to: {}", emailRequest.getRecipientEmail());

    
        if (shouldSkipDuplicateEmail(emailRequest)) {
            logger.info("[EmailService] Skipping duplicate email to: {} of type: {}", 
                    emailRequest.getRecipientEmail(), emailRequest.getNotificationType());
            return createSkippedLog(emailRequest);
        }

        EmailNotificationLog log = createLog(emailRequest);

        try {
            String emailContent = emailRequest.getBody();

   
            if (emailRequest.getTemplateName() != null && !emailRequest.getTemplateName().isEmpty()) {
                emailContent = renderTemplate(emailRequest.getTemplateName(), emailRequest.getTemplateVariables());
            }


            sendMimeEmail(emailRequest.getRecipientEmail(), emailRequest.getSubject(), emailContent, true);

        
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

    
  
    @Async
    public void sendEmailAsync(EmailRequest emailRequest) {
        logger.debug("[EmailService] Queuing email for async sending to: {}", emailRequest.getRecipientEmail());
        
        throttleIfNeeded();
        
        try {
            sendEmailSync(emailRequest);
        } catch (Exception e) {
            logger.error("[EmailService] Async email sending failed for: {}", emailRequest.getRecipientEmail(), e);
        }
    }


    @Async
    public void retryFailedEmails() {
        logger.info("[EmailService] Starting retry of failed emails");

        List<EmailNotificationLog> failedEmails = emailNotificationLogRepository.findRetryableFailedEmails();
        logger.info("[EmailService] Found {} emails to retry", failedEmails.size());

        for (EmailNotificationLog log : failedEmails) {
            try {
                logger.debug("[EmailService] Retrying email: {}", log.getId());
                log.recordRetryAttempt();

            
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

 
    public String renderTemplate(String templateName, java.util.Map<String, Object> variables) {
        try {
            logger.debug("[EmailService] Rendering template: {}", templateName);

            Context context = new Context();
            if (variables != null) {
                context.setVariables(variables);
            }

    
            context.setVariable("supportEmail", getSupportEmail());
            context.setVariable("appName", emailFromName);

            String template = "email/" + templateName;
            return templateEngine.process(template, context);

        } catch (Exception e) {
            logger.error("[EmailService] Failed to render template: {} - {}", templateName, e.getMessage());
            throw new RuntimeException("Template rendering failed: " + templateName, e);
        }
    }

    
  
     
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

    
     
    private boolean shouldSkipDuplicateEmail(EmailRequest emailRequest) {
        if (emailRequest.getNotificationType() == null) {
            return false;
        }

        LocalDateTime since = LocalDateTime.now().minusMinutes(5); 
        return emailNotificationLogRepository.existsRecentNotification(
                emailRequest.getRecipientEmail(),
                emailRequest.getNotificationType(),
                since
        );
    }

 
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

    
    private EmailNotificationLog createPendingLog(EmailRequest emailRequest) {
        EmailNotificationLog log = createLog(emailRequest);
        return emailNotificationLogRepository.save(log);
    }


    private EmailNotificationLog createSkippedLog(EmailRequest emailRequest) {
        EmailNotificationLog log = createLog(emailRequest);
        log.setEmailStatus(EmailStatus.BOUNCED);
        log.setErrorMessage("Email skipped due to duplicate (same type within throttle window)");
        return emailNotificationLogRepository.save(log);
    }

    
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

    private String stripHtmlToPlainText(String html) {
        if (html == null) return "";
        return html.replaceAll("<[^>]*>", "")
                .replaceAll("&nbsp;", " ")
                .replaceAll("&lt;", "<")
                .replaceAll("&gt;", ">")
                .replaceAll("&amp;", "&")
                .trim();
    }


    @Value("${app.email.support-email:support@talenttrack.com}")
    private String supportEmailValue;

    private String getSupportEmail() {
        return supportEmailValue;
    }


    @Transactional(readOnly = true)
    public java.util.Map<String, Long> getEmailStatistics() {
        java.util.Map<String, Long> stats = new java.util.HashMap<>();
        stats.put("total_sent", emailNotificationLogRepository.countByEmailStatus(EmailStatus.SENT));
        stats.put("total_failed", emailNotificationLogRepository.countByEmailStatus(EmailStatus.FAILED));
        stats.put("total_pending", emailNotificationLogRepository.countByEmailStatus(EmailStatus.PENDING));
        return stats;
    }

    
   
    @Transactional(readOnly = true)
    public List<EmailNotificationLog> getEmailLogsForRecipient(String email) {
        return emailNotificationLogRepository.findByRecipientEmail(email);
    }

    @Transactional(readOnly = true)
    public List<EmailNotificationLog> getFailedEmailsForRecipient(String email) {
        return emailNotificationLogRepository.findByRecipientEmailAndEmailStatus(email, EmailStatus.FAILED, 
                org.springframework.data.domain.PageRequest.of(0, 100)).getContent();
    }
}
