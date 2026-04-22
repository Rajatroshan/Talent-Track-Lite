package talenttrack.features.application.controller;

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
import talenttrack.features.application.service.ApplicationService;
import talenttrack.shared.dto.ApplicationRequest;
import talenttrack.shared.dto.ApplicationResponse;
import talenttrack.shared.model.enums.ApplicationStatus;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "Job application tracking and status management")
public class ApplicationController {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationController.class);
    private final ApplicationService applicationService;

    @PostMapping
    @Operation(summary = "Submit an application", description = "Creates a new application linking a candidate to a job. Fails if the job is not OPEN or the candidate already applied.")
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
        logger.info("[ApplicationController] POST /api/applications - New application for Job ID: {}, Candidate ID: {}", request.getJobId(), request.getCandidateId());
        ApplicationResponse response = applicationService.create(request);
        logger.info("[ApplicationController] Application created successfully - ID: {}, Status: APPLIED", response.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application by ID")
    public ResponseEntity<ApplicationResponse> getById(@PathVariable Long id) {
        logger.debug("[ApplicationController] GET /api/applications/{} - Fetching application details", id);
        ApplicationResponse response = applicationService.getById(id);
        logger.debug("[ApplicationController] Application retrieved - Status: {}", response.getStatus());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/candidate/{candidateId}")
    @Operation(summary = "List applications by candidate", description = "Returns all applications submitted by a specific candidate")
    public ResponseEntity<List<ApplicationResponse>> getByCandidate(@PathVariable Long candidateId) {
        return ResponseEntity.ok(applicationService.getByCandidate(candidateId));
    }

    @GetMapping("/job/{jobId}")
    @Operation(summary = "List applications for a job", description = "Returns all applications received for a specific job posting")
    public ResponseEntity<List<ApplicationResponse>> getByJob(@PathVariable Long jobId) {
        return ResponseEntity.ok(applicationService.getByJob(jobId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update application status", description = "Advance the application through the pipeline: APPLIED → SHORTLISTED → INTERVIEWING → OFFERED/REJECTED/HIRED")
    public ResponseEntity<ApplicationResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam ApplicationStatus status) {
        return ResponseEntity.ok(applicationService.updateStatus(id, status));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update application", description = "Updates an existing application's job or candidate reference. Requires ADMIN or RECRUITER role.")
    public ResponseEntity<ApplicationResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationRequest request) {
        logger.info("[ApplicationController] PUT /api/applications/{} - Updating application", id);
        ApplicationResponse response = applicationService.update(id, request);
        logger.info("[ApplicationController] Application {} updated successfully", id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete application", description = "Permanently deletes an application record. Requires ADMIN role.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        logger.info("[ApplicationController] DELETE /api/applications/{} - Deleting application", id);
        applicationService.delete(id);
        logger.info("[ApplicationController] Application {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }
}
