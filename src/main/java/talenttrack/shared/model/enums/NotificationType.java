package talenttrack.shared.model.enums;


//   Represents the type of email notification sent.
//  Used for tracking and filtering email logs.
//  
public enum NotificationType {
    // User notifications
    USER_REGISTRATION("User Registration", "Welcome email with login credentials"),
    
    // Candidate notifications
    CANDIDATE_CREATED("Candidate Created", "Confirmation email when candidate profile is created"),
    
    // Application notifications
    APPLICATION_SUBMITTED("Application Submitted", "Confirmation email when candidate applies for a job"),
    
    // Interview notifications
    INTERVIEW_SCHEDULED("Interview Scheduled", "Email sent when interview is scheduled"),
    INTERVIEW_UPDATED("Interview Updated", "Email sent when interview details are updated"),
    INTERVIEW_CANCELLED("Interview Cancelled", "Email sent when interview is cancelled"),
    INTERVIEW_REMINDER("Interview Reminder", "Reminder email for upcoming interview");

    private final String displayName;
    private final String description;

    NotificationType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
