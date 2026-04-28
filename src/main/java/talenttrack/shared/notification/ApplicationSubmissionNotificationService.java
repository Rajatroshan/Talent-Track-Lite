package talenttrack.shared.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.NotificationType;
import talenttrack.shared.service.EmailService;
import talenttrack.features.application.model.Application;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for sending application submission notification emails.
 * Sends confirmation email to candidates when they submit job applications.
 */
@Service
@RequiredArgsConstructor
public class ApplicationSubmissionNotificationService {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationSubmissionNotificationService.class);

    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a");

    /**
     * Send application submission confirmation email to candidate.
     *
     * @param application The submitted application
     * @return EmailNotificationLog entry
     */
    public EmailNotificationLog sendApplicationSubmissionEmail(Application application) {
        logger.info("[ApplicationSubmissionNotificationService] Preparing submission email for application: {} - Job: {}, Candidate: {}", 
                application.getId(), application.getJob().getTitle(), application.getCandidate().getFullName());

        try {
            String candidateEmail = application.getCandidate().getEmail();
            String candidateName = application.getCandidate().getFullName();
            String jobTitle = application.getJob().getTitle();
            String jobDescription = application.getJob().getDescription() != null ? 
                    application.getJob().getDescription().substring(0, Math.min(200, application.getJob().getDescription().length())) + "..." : 
                    "N/A";

            String applicationDate = application.getAppliedAt() != null ? 
                    application.getAppliedAt().format(DATE_FORMATTER) : 
                    "Today";

            // Prepare template variables
            Map<String, Object> variables = new HashMap<>();
            variables.put("candidateName", candidateName);
            variables.put("jobTitle", jobTitle);
            variables.put("jobDepartment", application.getJob().getDepartment() != null ? application.getJob().getDepartment() : "Not specified");
            variables.put("jobDescription", jobDescription);
            variables.put("applicationDate", applicationDate);
            variables.put("applicationStatus", application.getStatus().toString());
            variables.put("applicationId", application.getId());

            // Create email request
            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Application Received - " + jobTitle + " @ TalentTrack")
                    .templateName("application-submitted-email")
                    .templateVariables(variables)
                    .notificationType(NotificationType.APPLICATION_SUBMITTED)
                    .relatedEntityRef("application:" + application.getId())
                    .async(true)
                    .priority(8)
                    .build();

            logger.debug("[ApplicationSubmissionNotificationService] Sending application submission email to: {}", candidateEmail);
            
            // Send email
            EmailNotificationLog log = emailService.sendEmail(emailRequest);
            
            logger.info("[ApplicationSubmissionNotificationService] Application submission email queued for: {} (Application ID: {})", 
                    candidateEmail, application.getId());
            
            return log;

        } catch (Exception e) {
            logger.error("[ApplicationSubmissionNotificationService] Failed to send application submission email for application: {} - {}", 
                    application.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send application submission email", e);
        }
    }

    /**
     * Send application status update email to candidate.
     *
     * @param application The application with updated status
     * @param statusMessage Human-readable message about the status change
     * @return EmailNotificationLog entry
     */
    public EmailNotificationLog sendApplicationStatusUpdateEmail(Application application, String statusMessage) {
        logger.info("[ApplicationSubmissionNotificationService] Sending status update email for application: {}", application.getId());

        try {
            String candidateEmail = application.getCandidate().getEmail();
            String candidateName = application.getCandidate().getFullName();

            Map<String, Object> variables = new HashMap<>();
            variables.put("candidateName", candidateName);
            variables.put("jobTitle", application.getJob().getTitle());
            variables.put("applicationStatus", application.getStatus().toString());
            variables.put("statusMessage", statusMessage);
            variables.put("applicationId", application.getId());

            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Application Status Update - " + application.getJob().getTitle())
                    .body("Your application status has been updated: " + statusMessage)
                    .notificationType(NotificationType.APPLICATION_SUBMITTED)
                    .relatedEntityRef("application:" + application.getId())
                    .async(true)
                    .priority(7)
                    .build();

            return emailService.sendEmail(emailRequest);

        } catch (Exception e) {
            logger.error("[ApplicationSubmissionNotificationService] Failed to send status update email for application: {} - {}", 
                    application.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send application status update email", e);
        }
    }

    /**
     * Send application rejection email to candidate.
     *
     * @param application The rejected application
     * @param rejectionReason Optional reason for rejection
     * @return EmailNotificationLog entry
     */
    public EmailNotificationLog sendApplicationRejectionEmail(Application application, String rejectionReason) {
        logger.info("[ApplicationSubmissionNotificationService] Sending rejection email for application: {}", application.getId());

        try {
            String candidateEmail = application.getCandidate().getEmail();
            String candidateName = application.getCandidate().getFullName();

            Map<String, Object> variables = new HashMap<>();
            variables.put("candidateName", candidateName);
            variables.put("jobTitle", application.getJob().getTitle());
            variables.put("rejectionReason", rejectionReason != null ? rejectionReason : "Thank you for your application.");
            variables.put("applicationId", application.getId());

            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Application Update - " + application.getJob().getTitle())
                    .body("Thank you for applying to " + application.getJob().getTitle() + ". " + 
                            (rejectionReason != null ? rejectionReason : "We appreciate your interest."))
                    .notificationType(NotificationType.APPLICATION_SUBMITTED)
                    .relatedEntityRef("application:" + application.getId())
                    .async(true)
                    .priority(6)
                    .build();

            return emailService.sendEmail(emailRequest);

        } catch (Exception e) {
            logger.error("[ApplicationSubmissionNotificationService] Failed to send rejection email for application: {} - {}", 
                    application.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send application rejection email", e);
        }
    }
}
