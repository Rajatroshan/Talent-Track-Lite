package talenttrack.shared.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.NotificationType;
import talenttrack.shared.service.EmailService;
import talenttrack.features.interview.model.Interview;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for sending interview-related notification emails.
 * Sends emails to both candidates and interviewers for interview scheduling and updates.
 */
@Service
@RequiredArgsConstructor
public class InterviewNotificationService {
    private static final Logger logger = LoggerFactory.getLogger(InterviewNotificationService.class);

    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a");

    /**
     * Send interview scheduled notification to both candidate and interviewer.
     *
     * @param interview The scheduled interview
     * @return List of EmailNotificationLog entries (one for candidate, one for interviewer)
     */
    public List<EmailNotificationLog> sendInterviewScheduledEmails(Interview interview) {
        logger.info("[InterviewNotificationService] Preparing scheduled notification for interview: {} (Candidate: {}, Interviewer: {})", 
                interview.getId(), 
                interview.getApplication().getCandidate().getFullName(),
                interview.getInterviewer().getFullName());

        List<EmailNotificationLog> logs = new ArrayList<>();

        try {
            // Extract common information
            String candidateName = interview.getApplication().getCandidate().getFullName();
            String candidateEmail = interview.getApplication().getCandidate().getEmail();
            String jobTitle = interview.getApplication().getJob().getTitle();
            String interviewerName = interview.getInterviewer().getFullName();
            String interviewerEmail = interview.getInterviewer().getEmail();
            String interviewDate = interview.getScheduledAt().format(DATE_FORMATTER);
            String interviewTime = interview.getScheduledAt().format(TIME_FORMATTER) + 
                    " - " + interview.getScheduledAt().plusHours(1).format(TIME_FORMATTER);

            // Determine interview type
            String interviewType = determineInterviewType(interview.getRound());

            // ── Email to Candidate ──────────────────────────────────────

            Map<String, Object> candidateVariables = new HashMap<>();
            candidateVariables.put("recipientName", candidateName);
            candidateVariables.put("candidateName", candidateName);
            candidateVariables.put("jobTitle", jobTitle);
            candidateVariables.put("interviewDate", interviewDate);
            candidateVariables.put("interviewTime", interviewTime);
            candidateVariables.put("interviewType", interviewType);
            candidateVariables.put("interviewRound", interview.getRound());
            candidateVariables.put("interviewerName", interviewerName);
            candidateVariables.put("interviewerEmail", interviewerEmail);
            candidateVariables.put("googleMeetLink", interview.getGoogleMeetLink());
            candidateVariables.put("interviewId", interview.getId());

            EmailRequest candidateEmailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Interview Scheduled - " + jobTitle + " @ TalentTrack")
                    .templateName("interview-scheduled-email")
                    .templateVariables(candidateVariables)
                    .notificationType(NotificationType.INTERVIEW_SCHEDULED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(9)
                    .build();

            logger.debug("[InterviewNotificationService] Sending interview scheduled email to candidate: {}", candidateEmail);
            EmailNotificationLog candidateLog = emailService.sendEmail(candidateEmailRequest);
            logs.add(candidateLog);

            // ── Email to Interviewer ────────────────────────────────────

            Map<String, Object> interviewerVariables = new HashMap<>();
            interviewerVariables.put("recipientName", interviewerName);
            interviewerVariables.put("candidateName", candidateName);
            interviewerVariables.put("jobTitle", jobTitle);
            interviewerVariables.put("interviewDate", interviewDate);
            interviewerVariables.put("interviewTime", interviewTime);
            interviewerVariables.put("interviewType", interviewType);
            interviewerVariables.put("interviewRound", interview.getRound());
            interviewerVariables.put("candidateEmail", candidateEmail);
            interviewerVariables.put("googleMeetLink", interview.getGoogleMeetLink());
            interviewerVariables.put("interviewId", interview.getId());

            EmailRequest interviewerEmailRequest = EmailRequest.builder()
                    .recipientEmail(interviewerEmail)
                    .recipientName(interviewerName)
                    .subject("Interview Scheduled - " + candidateName + " for " + jobTitle)
                    .templateName("interview-scheduled-email")
                    .templateVariables(interviewerVariables)
                    .notificationType(NotificationType.INTERVIEW_SCHEDULED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(9)
                    .build();

            logger.debug("[InterviewNotificationService] Sending interview scheduled email to interviewer: {}", interviewerEmail);
            EmailNotificationLog interviewerLog = emailService.sendEmail(interviewerEmailRequest);
            logs.add(interviewerLog);

            logger.info("[InterviewNotificationService] Interview scheduled emails queued for interview: {}", interview.getId());

        } catch (Exception e) {
            logger.error("[InterviewNotificationService] Failed to send interview scheduled emails for interview: {} - {}", 
                    interview.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send interview scheduled emails", e);
        }

        return logs;
    }

    /**
     * Send interview updated notification to both candidate and interviewer.
     *
     * @param interview The updated interview
     * @param changedFields Map of changed fields with old and new values
     * @return List of EmailNotificationLog entries
     */
    public List<EmailNotificationLog> sendInterviewUpdatedEmails(Interview interview, Map<String, Map<String, String>> changedFields) {
        logger.info("[InterviewNotificationService] Preparing update notification for interview: {}", interview.getId());

        List<EmailNotificationLog> logs = new ArrayList<>();

        try {
            String candidateName = interview.getApplication().getCandidate().getFullName();
            String candidateEmail = interview.getApplication().getCandidate().getEmail();
            String jobTitle = interview.getApplication().getJob().getTitle();
            String interviewerName = interview.getInterviewer().getFullName();
            String interviewerEmail = interview.getInterviewer().getEmail();
            String interviewDate = interview.getScheduledAt().format(DATE_FORMATTER);
            String interviewTime = interview.getScheduledAt().format(TIME_FORMATTER) + 
                    " - " + interview.getScheduledAt().plusHours(1).format(TIME_FORMATTER);
            String interviewType = determineInterviewType(interview.getRound());

            // ── Email to Candidate ──────────────────────────────────────

            Map<String, Object> candidateVariables = new HashMap<>();
            candidateVariables.put("recipientName", candidateName);
            candidateVariables.put("candidateName", candidateName);
            candidateVariables.put("jobTitle", jobTitle);
            candidateVariables.put("interviewDate", interviewDate);
            candidateVariables.put("interviewTime", interviewTime);
            candidateVariables.put("interviewType", interviewType);
            candidateVariables.put("interviewRound", interview.getRound());
            candidateVariables.put("interviewerName", interviewerName);
            candidateVariables.put("interviewerEmail", interviewerEmail);
            candidateVariables.put("googleMeetLink", interview.getGoogleMeetLink());
            candidateVariables.put("changedFields", convertChangesToEmailFormat(changedFields));
            candidateVariables.put("interviewId", interview.getId());

            EmailRequest candidateEmailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Interview Updated - " + jobTitle)
                    .templateName("interview-updated-email")
                    .templateVariables(candidateVariables)
                    .notificationType(NotificationType.INTERVIEW_UPDATED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(8)
                    .build();

            logger.debug("[InterviewNotificationService] Sending interview updated email to candidate: {}", candidateEmail);
            EmailNotificationLog candidateLog = emailService.sendEmail(candidateEmailRequest);
            logs.add(candidateLog);

            // ── Email to Interviewer ────────────────────────────────────

            Map<String, Object> interviewerVariables = new HashMap<>();
            interviewerVariables.put("recipientName", interviewerName);
            interviewerVariables.put("candidateName", candidateName);
            interviewerVariables.put("jobTitle", jobTitle);
            interviewerVariables.put("interviewDate", interviewDate);
            interviewerVariables.put("interviewTime", interviewTime);
            interviewerVariables.put("interviewType", interviewType);
            interviewerVariables.put("googleMeetLink", interview.getGoogleMeetLink());
            interviewerVariables.put("changedFields", convertChangesToEmailFormat(changedFields));
            interviewerVariables.put("interviewId", interview.getId());

            EmailRequest interviewerEmailRequest = EmailRequest.builder()
                    .recipientEmail(interviewerEmail)
                    .recipientName(interviewerName)
                    .subject("Interview Updated - " + candidateName)
                    .templateName("interview-updated-email")
                    .templateVariables(interviewerVariables)
                    .notificationType(NotificationType.INTERVIEW_UPDATED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(8)
                    .build();

            logger.debug("[InterviewNotificationService] Sending interview updated email to interviewer: {}", interviewerEmail);
            EmailNotificationLog interviewerLog = emailService.sendEmail(interviewerEmailRequest);
            logs.add(interviewerLog);

            logger.info("[InterviewNotificationService] Interview updated emails queued for interview: {}", interview.getId());

        } catch (Exception e) {
            logger.error("[InterviewNotificationService] Failed to send interview updated emails for interview: {} - {}", 
                    interview.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send interview updated emails", e);
        }

        return logs;
    }

    /**
     * Send interview cancellation notification.
     *
     * @param interview The cancelled interview
     * @param cancellationReason Reason for cancellation
     * @return List of EmailNotificationLog entries
     */
    public List<EmailNotificationLog> sendInterviewCancelledEmails(Interview interview, String cancellationReason) {
        logger.info("[InterviewNotificationService] Sending cancellation notification for interview: {}", interview.getId());

        List<EmailNotificationLog> logs = new ArrayList<>();

        try {
            String candidateName = interview.getApplication().getCandidate().getFullName();
            String candidateEmail = interview.getApplication().getCandidate().getEmail();
            String jobTitle = interview.getApplication().getJob().getTitle();

            // Email to candidate
            EmailRequest candidateEmailRequest = EmailRequest.builder()
                    .recipientEmail(candidateEmail)
                    .recipientName(candidateName)
                    .subject("Interview Cancelled - " + jobTitle)
                    .body("We regret to inform you that your interview for " + jobTitle + 
                            " has been cancelled. " + (cancellationReason != null ? cancellationReason : ""))
                    .notificationType(NotificationType.INTERVIEW_CANCELLED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(7)
                    .build();

            logs.add(emailService.sendEmail(candidateEmailRequest));

            // Email to interviewer
            EmailRequest interviewerEmailRequest = EmailRequest.builder()
                    .recipientEmail(interview.getInterviewer().getEmail())
                    .recipientName(interview.getInterviewer().getFullName())
                    .subject("Interview Cancelled - " + candidateName)
                    .body("Interview with " + candidateName + " for " + jobTitle + 
                            " has been cancelled. " + (cancellationReason != null ? cancellationReason : ""))
                    .notificationType(NotificationType.INTERVIEW_CANCELLED)
                    .relatedEntityRef("interview:" + interview.getId())
                    .async(true)
                    .priority(7)
                    .build();

            logs.add(emailService.sendEmail(interviewerEmailRequest));

        } catch (Exception e) {
            logger.error("[InterviewNotificationService] Failed to send interview cancellation emails for interview: {} - {}", 
                    interview.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to send interview cancellation emails", e);
        }

        return logs;
    }

    /**
     * Determine interview type based on round number.
     */
    private String determineInterviewType(Integer round) {
        if (round == null || round == 1) {
            return "Initial Screening";
        } else if (round == 2) {
            return "Technical Round";
        } else if (round == 3) {
            return "System Design Round";
        } else if (round == 4) {
            return "HR Round";
        } else {
            return "Round " + round;
        }
    }

    /**
     * Convert changed fields map to email-friendly format.
     */
    private List<Map<String, String>> convertChangesToEmailFormat(Map<String, Map<String, String>> changedFields) {
        List<Map<String, String>> result = new ArrayList<>();
        if (changedFields != null) {
            changedFields.forEach((field, changes) -> {
                Map<String, String> item = new HashMap<>();
                item.put("field", field);
                item.put("oldValue", changes.get("old"));
                item.put("newValue", changes.get("new"));
                result.add(item);
            });
        }
        return result;
    }
}
