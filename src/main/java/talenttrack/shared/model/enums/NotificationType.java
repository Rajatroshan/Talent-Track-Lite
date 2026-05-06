package talenttrack.shared.model.enums;


public enum NotificationType {
    USER_REGISTRATION("User Registration", "Welcome email with login credentials"),
    
    CANDIDATE_CREATED("Candidate Created", "Confirmation email when candidate profile is created"),
    
    APPLICATION_SUBMITTED("Application Submitted", "Confirmation email when candidate applies for a job"),
    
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
