package talenttrack.features.interview.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import talenttrack.features.interview.service.InterviewService;
import talenttrack.shared.dto.InterviewRequest;
import talenttrack.shared.dto.InterviewResponse;
import talenttrack.shared.model.enums.InterviewStatus;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
@Tag(name = "Interviews", description = "Interview scheduling and status tracking")
public class InterviewController {
    private static final Logger logger = LoggerFactory.getLogger(InterviewController.class);
    private final InterviewService interviewService;

    @PostMapping
    @Operation(summary = "Schedule an interview", description = "Schedules a new interview for an application. Requires ADMIN or RECRUITER role.")
    public ResponseEntity<InterviewResponse> schedule(@Valid @RequestBody InterviewRequest request) {
        logger.info("[InterviewController] POST /api/interviews - Scheduling interview for Application ID: {}, Interviewer: {}", request.getApplicationId(), request.getInterviewerId());
        InterviewResponse response = interviewService.schedule(request);
        logger.info("[InterviewController] Interview scheduled successfully - ID: {}, Round: {}, Status: SCHEDULED", response.getId(), response.getRound());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get interview by ID")
    public ResponseEntity<InterviewResponse> getById(@PathVariable Long id) {
        logger.debug("[InterviewController] GET /api/interviews/{} - Fetching interview details", id);
        InterviewResponse response = interviewService.getById(id);
        logger.debug("[InterviewController] Interview retrieved - Status: {}, Round: {}", response.getStatus(), response.getRound());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update interview", description = "Updates an existing interview details. Requires ADMIN or RECRUITER role.")
    public ResponseEntity<InterviewResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody InterviewRequest request) {
        logger.info("[InterviewController] PUT /api/interviews/{} - Updating interview", id);
        InterviewResponse response = interviewService.update(id, request);
        logger.info("[InterviewController] Interview {} updated successfully", id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/application/{applicationId}")
    @Operation(summary = "List interviews for an application", description = "Returns all interview rounds for a specific application")
    public ResponseEntity<List<InterviewResponse>> getByApplication(@PathVariable Long applicationId) {
        return ResponseEntity.ok(interviewService.getByApplication(applicationId));
    }

    @GetMapping("/interviewer/{interviewerId}")
    @Operation(summary = "List interviews by interviewer", description = "Returns all interviews assigned to a specific interviewer")
    public ResponseEntity<List<InterviewResponse>> getByInterviewer(@PathVariable Long interviewerId) {
        return ResponseEntity.ok(interviewService.getByInterviewer(interviewerId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update interview status", description = "Mark interview as COMPLETED or CANCELLED")
    public ResponseEntity<InterviewResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam InterviewStatus status) {
        return ResponseEntity.ok(interviewService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete interview", description = "Permanently deletes an interview record. Requires ADMIN role.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        logger.info("[InterviewController] DELETE /api/interviews/{} - Deleting interview", id);
        interviewService.delete(id);
        logger.info("[InterviewController] Interview {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }
}
