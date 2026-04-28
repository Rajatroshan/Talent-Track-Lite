package talenttrack.shared.dto;

import java.util.HashMap;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import talenttrack.shared.model.enums.NotificationType;

/**
 * Data transfer object for email notifications.
 * Contains all information needed to send an email.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailRequest {

    /**
     * Email address of the recipient.
     */
    @NonNull
    private String recipientEmail;

    /**
     * Name of the recipient.
     */
    private String recipientName;

    /**
     * Email subject line.
     */
    @NonNull
    private String subject;

    /**
     * Email body (can be plain text or HTML).
     */
    private String body;

    /**
     * Email template name (without extension, e.g., "user-registration-email").
     * If provided, body will be generated from template using templateVariables.
     */
    private String templateName;

    /**
     * Variables to be used in template processing.
     * Example: {name: "John Doe", loginUrl: "http://..."}
     */
    @Builder.Default
    private Map<String, Object> templateVariables = new HashMap<>();

    /**
     * Type of notification for logging and tracking.
     */
    private NotificationType notificationType;

    /**
     * Reference to related entity for tracking (e.g., "user:123").
     */
    private String relatedEntityRef;

    /**
     * Whether to send this email asynchronously (default: true).
     */
    @Builder.Default
    private boolean async = true;

    /**
     * Priority level for email sending (1-10, where 10 is highest).
     * Used for queue ordering in async scenarios.
     */
    @Builder.Default
    private int priority = 5;

    /**
     * Add a variable to be used in template processing.
     */
    public EmailRequest addVariable(String key, Object value) {
        this.templateVariables.put(key, value);
        return this;
    }

    /**
     * Add multiple variables at once.
     */
    public EmailRequest addVariables(Map<String, Object> variables) {
        this.templateVariables.putAll(variables);
        return this;
    }
}
