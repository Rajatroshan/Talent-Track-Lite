package talenttrack.shared.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;

import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.NotificationType;
import talenttrack.shared.service.EmailService;
import talenttrack.features.candidate.model.Candidate;

import java.util.HashMap;
import java.util.Map;


@Service
@RequiredArgsConstructor
public class CandidateCreationNotificationService {
    private static final Logger logger = LoggerFactory.getLogger(CandidateCreationNotificationService.class);

    private final EmailService emailService;

   
    public EmailNotificationLog sendCandidateCreationEmail(Candidate candidate) {
        logger.info("[CandidateCreationNotificationService] Preparing candidate creation email for: {} ({})", 
                candidate.getFullName(), candidate.getEmail());

        try {
            Map<String, Object> variables = new HashMap<>();
            variables.put("candidateName", candidate.getFullName());
            variables.put("candidateEmail", candidate.getEmail());
            variables.put("candidatePhone", candidate.getPhone() != null ? candidate.getPhone() : "Not provided");
            variables.put("candidateSkills", candidate.getSkills() != null ? candidate.getSkills() : "Not specified");
            variables.put("candidateId", candidate.getId());

            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(candidate.getEmail())
                    .recipientName(candidate.getFullName())
                    .subject("Welcome to TalentTrack - Your Candidate Profile is Active")
                    .templateName("candidate-created-email")
                    .templateVariables(variables)
                    .notificationType(NotificationType.CANDIDATE_CREATED)
                    .relatedEntityRef("candidate:" + candidate.getId())
                    .async(true)
                    .priority(8)
                    .build();

            logger.debug("[CandidateCreationNotificationService] Sending candidate creation email to: {}", candidate.getEmail());
            
            EmailNotificationLog log = emailService.sendEmail(emailRequest);
            
            logger.info("[CandidateCreationNotificationService] Candidate creation email queued for: {} ({})", 
                    candidate.getFullName(), candidate.getEmail());
            
            return log;

        } catch (Exception e) {
            logger.error("[CandidateCreationNotificationService] Failed to send candidate creation email for: {} - {}", 
                    candidate.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send candidate creation email", e);
        }
    }

    public EmailNotificationLog sendProfileUpdateReminderEmail(Candidate candidate, String updateMessage) {
        logger.info("[CandidateCreationNotificationService] Sending profile update reminder to: {}", candidate.getEmail());

        try {
            Map<String, Object> variables = new HashMap<>();
            variables.put("candidateName", candidate.getFullName());
            variables.put("candidateEmail", candidate.getEmail());
            variables.put("updateMessage", updateMessage);
            variables.put("skills", candidate.getSkills() != null ? candidate.getSkills() : "Not updated");

            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(candidate.getEmail())
                    .recipientName(candidate.getFullName())
                    .subject("Your TalentTrack Profile Has Been Updated")
                    .body("Your candidate profile has been updated with the following changes: " + updateMessage)
                    .notificationType(NotificationType.CANDIDATE_CREATED)
                    .relatedEntityRef("candidate:" + candidate.getId())
                    .async(true)
                    .priority(5)
                    .build();

            return emailService.sendEmail(emailRequest);

        } catch (Exception e) {
            logger.error("[CandidateCreationNotificationService] Failed to send profile update reminder to: {} - {}", 
                    candidate.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send profile update reminder email", e);
        }
    }
}
