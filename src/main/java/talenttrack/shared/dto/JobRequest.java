package talenttrack.shared.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import talenttrack.shared.model.enums.JobStatus;

@Data
public class JobRequest {

    @NotBlank(message = "Job title is required")
    private String title;

    private String description;

    private String location;

    private String department;

    private JobStatus status;
}
