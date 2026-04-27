package talenttrack.shared.notification;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import talenttrack.features.user.model.User;
import talenttrack.shared.dto.EmailRequest;
import talenttrack.shared.model.EmailNotificationLog;
import talenttrack.shared.model.enums.NotificationType;
import talenttrack.shared.service.EmailService;

/**
 * Service for sending user registration notification emails.
 * Sends welcome email with login credentials to newly registered users.
 */
@Service
@RequiredArgsConstructor
public class UserRegistrationNotificationService {
    private static final Logger logger = LoggerFactory.getLogger(UserRegistrationNotificationService.class);

    private final EmailService emailService;

    @Value("${app.email.login-url:http://localhost:8081/login}")
    private String loginUrl;

    /**
     * Send registration confirmation email to a newly registered user.
     * Includes login credentials and initial setup instructions.
     *
     * @param user The newly registered user
     * @param plainPassword The plain text password before encoding (only known at registration time)
     * @return EmailNotificationLog entry
     */
    public EmailNotificationLog sendRegistrationEmail(User user, String plainPassword) {
        logger.info("[UserRegistrationNotificationService] Preparing registration email for user: {} ({})", 
                user.getFullName(), user.getEmail());

        try {
            // Prepare template variables
            Map<String, Object> variables = new HashMap<>();
            variables.put("name", user.getFullName());
            variables.put("userId", user.getId());
            variables.put("email", user.getEmail());
            variables.put("password", plainPassword);
            variables.put("role", user.getRole().getName());
            variables.put("loginUrl", loginUrl);

            // Create email request
            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(user.getEmail())
                    .recipientName(user.getFullName())
                    .subject("Welcome to TalentTrack - Your Account is Ready!")
                    .templateName("user-registration-email")
                    .templateVariables(variables)
                    .notificationType(NotificationType.USER_REGISTRATION)
                    .relatedEntityRef("user:" + user.getId())
                    .async(true)
                    .priority(10)  // High priority
                    .build();

            logger.debug("[UserRegistrationNotificationService] Sending registration email to: {}", user.getEmail());
            
            // Send email
            EmailNotificationLog log = emailService.sendEmail(emailRequest);
            
            logger.info("[UserRegistrationNotificationService] Registration email queued for user: {} ({})", 
                    user.getFullName(), user.getEmail());
            
            return log;

        } catch (Exception e) {
            logger.error("[UserRegistrationNotificationService] Failed to send registration email for user: {} - {}", 
                    user.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send registration email", e);
        }
    }

    /**
     * Send a welcome email to an admin user with additional admin setup instructions.
     *
     * @param user The newly registered admin user
     * @param plainPassword The plain text password
     * @return EmailNotificationLog entry
     */
    public EmailNotificationLog sendAdminWelcomeEmail(User user, String plainPassword) {
        logger.info("[UserRegistrationNotificationService] Sending admin welcome email to: {}", user.getEmail());

        try {
            Map<String, Object> variables = new HashMap<>();
            variables.put("name", user.getFullName());
            variables.put("userId", user.getId());
            variables.put("email", user.getEmail());
            variables.put("password", plainPassword);
            variables.put("role", "Administrator");
            variables.put("loginUrl", loginUrl);
            variables.put("isAdmin", true);

            EmailRequest emailRequest = EmailRequest.builder()
                    .recipientEmail(user.getEmail())
                    .recipientName(user.getFullName())
                    .subject("TalentTrack Admin Account - Setup Required")
                    .templateName("user-registration-email")
                    .templateVariables(variables)
                    .notificationType(NotificationType.USER_REGISTRATION)
                    .relatedEntityRef("user:" + user.getId())
                    .async(true)
                    .priority(9)
                    .build();

            return emailService.sendEmail(emailRequest);

        } catch (Exception e) {
            logger.error("[UserRegistrationNotificationService] Failed to send admin welcome email to: {} - {}", 
                    user.getEmail(), e.getMessage(), e);
            throw new RuntimeException("Failed to send admin welcome email", e);
        }
    }
}
