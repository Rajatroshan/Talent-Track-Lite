package talenttrack.shared.model.enums;


 
public enum EmailStatus {
    PENDING("Email is waiting to be sent"),
    SENT("Email has been sent successfully"),
    FAILED("Email failed to send"),
    BOUNCED("Email was bounced by recipient server"),
    UNDELIVERABLE("Email is permanently undeliverable");

    private final String description;

    EmailStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
