package talenttrack.shared.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewRequest {

    @NotNull(message = "Application ID is required")
    private Long applicationId;

    @NotNull(message = "Interviewer ID is required")
    private Long interviewerId;

    @NotNull(message = "Scheduled time is required")
    private LocalDateTime scheduledAt;

    private Integer round;

    /**
     * Google Meet link for the interview (optional).
     * Can be added/updated at the time of scheduling or later.
     */
    private String googleMeetLink;
}
