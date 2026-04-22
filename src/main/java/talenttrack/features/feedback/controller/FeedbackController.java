package talenttrack.features.feedback.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import talenttrack.features.feedback.service.FeedbackService;
import talenttrack.shared.dto.FeedbackRequest;
import talenttrack.shared.dto.FeedbackResponse;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
@Tag(name = "Feedback", description = "Post-interview feedback and verdicts")
public class FeedbackController {
    private static final Logger logger = LoggerFactory.getLogger(FeedbackController.class);
    private final FeedbackService feedbackService;

    @PostMapping
    @Operation(summary = "Submit feedback", description = "Submit interview feedback with a 1-5 rating and verdict. Interview must be COMPLETED. Requires ADMIN or INTERVIEWER role.")
    public ResponseEntity<FeedbackResponse> create(
            @Valid @RequestBody FeedbackRequest request,
            @Parameter(description = "ID of the user giving feedback") @RequestParam Long userId) {
        logger.info("[FeedbackController] POST /api/feedback - Submitting feedback for Interview ID: {}, Verdict: {}", request.getInterviewId(), request.getVerdict());
        FeedbackResponse response = feedbackService.create(request, userId);
        logger.info("[FeedbackController] Feedback submitted successfully - ID: {}, Rating: {}/5", response.getId(), response.getRating());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get feedback by ID")
    public ResponseEntity<FeedbackResponse> getById(@PathVariable Long id) {
        logger.debug("[FeedbackController] GET /api/feedback/{} - Fetching feedback details", id);
        FeedbackResponse response = feedbackService.getById(id);
        logger.debug("[FeedbackController] Feedback retrieved - Rating: {}/5, Verdict: {}", response.getRating(), response.getVerdict());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/interview/{interviewId}")
    @Operation(summary = "List feedback for an interview", description = "Returns all feedback submitted for a specific interview")
    public ResponseEntity<List<FeedbackResponse>> getByInterview(@PathVariable Long interviewId) {
        return ResponseEntity.ok(feedbackService.getByInterview(interviewId));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "List feedback by user", description = "Returns all feedback submitted by a specific interviewer")
    public ResponseEntity<List<FeedbackResponse>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(feedbackService.getByUser(userId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update feedback", description = "Updates existing interview feedback and verdict. Requires ADMIN or INTERVIEWER role.")
    public ResponseEntity<FeedbackResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request) {
        logger.info("[FeedbackController] PUT /api/feedback/{} - Updating feedback", id);
        FeedbackResponse response = feedbackService.update(id, request);
        logger.info("[FeedbackController] Feedback {} updated successfully", id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete feedback", description = "Permanently deletes feedback record. Requires ADMIN role.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        logger.info("[FeedbackController] DELETE /api/feedback/{} - Deleting feedback", id);
        feedbackService.delete(id);
        logger.info("[FeedbackController] Feedback {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }
}
