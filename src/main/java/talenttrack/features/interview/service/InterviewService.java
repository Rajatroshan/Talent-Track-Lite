package talenttrack.features.interview.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import talenttrack.features.application.model.Application;
import talenttrack.features.application.repository.ApplicationRepository;
import talenttrack.features.interview.model.Interview;
import talenttrack.features.interview.repository.InterviewRepository;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.InterviewRequest;
import talenttrack.shared.dto.InterviewResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.model.enums.InterviewStatus;
import talenttrack.shared.notification.InterviewNotificationService;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewService {

    private static final Logger logger = LoggerFactory.getLogger(InterviewService.class);

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final InterviewNotificationService interviewNotificationService;

    public InterviewResponse schedule(InterviewRequest request) {
        Application application = applicationRepository.findById(request.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", request.getApplicationId()));

        User interviewer = userRepository.findById(request.getInterviewerId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getInterviewerId()));

        LocalDateTime minimumAllowedDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        if (request.getScheduledAt().isBefore(minimumAllowedDateTime)) {
            throw new IllegalArgumentException("Interview date and time must be present or future.");
        }

        List<Interview> existingInterviewsForCandidate = interviewRepository.findByCandidateId(application.getCandidate().getId());

        // Same candidate + same job is never allowed again, even if an earlier interview was cancelled.
        boolean sameJobAlreadyScheduled = existingInterviewsForCandidate.stream()
            .anyMatch(i -> i.getApplication().getJob().getId().equals(application.getJob().getId()));
        if (sameJobAlreadyScheduled) {
            logger.warn("[InterviewService] Candidate {} already has an interview for job {}", 
                application.getCandidate().getId(), application.getJob().getId());
            throw new IllegalStateException("This candidate already has an interview scheduled for the same job role.");
        }

        // Different jobs are allowed, but the date/time must not clash with another interview for the same candidate.
        boolean sameDateTimeExists = existingInterviewsForCandidate.stream()
            .filter(i -> i.getStatus() != InterviewStatus.CANCELLED)
            .anyMatch(i -> i.getScheduledAt().equals(request.getScheduledAt()));

        if (sameDateTimeExists) {
            logger.warn("[InterviewService] Candidate {} already has another interview at {}", 
                application.getCandidate().getId(), request.getScheduledAt());
            throw new IllegalStateException("This candidate already has another interview at the same date and time. Please choose a different slot.");
        }

        int round = 1;
        if (request.getRound() != null) {
            round = request.getRound();
        }

        Interview interview = Interview.builder()
            .application(application)
            .interviewer(interviewer)
            .scheduledAt(request.getScheduledAt())
            .round(round)
            .status(InterviewStatus.SCHEDULED)
            .googleMeetLink(request.getGoogleMeetLink())
            .build();

        // Update application status to INTERVIEWING when interview is scheduled
        application.setStatus(talenttrack.shared.model.enums.ApplicationStatus.INTERVIEWING);
        applicationRepository.save(application);

        Interview savedInterview = interviewRepository.save(interview);

        // Send interview scheduled notification emails to candidate and interviewer
        try {
            interviewNotificationService.sendInterviewScheduledEmails(savedInterview);
        } catch (Exception e) {
            logger.error("[InterviewService] Failed to send interview scheduled emails for interview: {} - {}", 
                    savedInterview.getId(), e.getMessage());
            // Don't fail the interview scheduling if email sending fails
        }

        return InterviewResponse.fromEntity(savedInterview);
    }

    @Transactional(readOnly = true)
    public InterviewResponse getById(Long id) {
        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview", "id", id));
        return InterviewResponse.fromEntity(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getByApplication(Long applicationId) {
        return interviewRepository.findByApplicationId(applicationId).stream()
                .map(InterviewResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getAll() {
        return interviewRepository.findAll().stream()
                .map(InterviewResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<InterviewResponse> getAllPaged(InterviewStatus status, Pageable pageable) {
        Page<Interview> page;
        if (status != null) {
            page = interviewRepository.findByStatus(status, pageable);
        } else {
            page = interviewRepository.findAll(pageable);
        }
        return PagedResponse.from(page, InterviewResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getByDateRange(LocalDateTime start, LocalDateTime end) {
        return interviewRepository.findByScheduledAtBetween(start, end).stream()
                .map(InterviewResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getByInterviewer(Long interviewerId) {
        return interviewRepository.findByInterviewerId(interviewerId).stream()
                .map(InterviewResponse::fromEntity)
                .toList();
    }

    public InterviewResponse update(Long id, InterviewRequest request) {
        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview", "id", id));

        Application application = applicationRepository.findById(request.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", request.getApplicationId()));

        User interviewer = userRepository.findById(request.getInterviewerId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getInterviewerId()));

        LocalDateTime minimumAllowedDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        if (request.getScheduledAt().isBefore(minimumAllowedDateTime)) {
            throw new IllegalArgumentException("Interview date and time must be present or future.");
        }

        // Track changed fields for notification
        Map<String, Map<String, String>> changedFields = new HashMap<>();

        if (!interview.getScheduledAt().equals(request.getScheduledAt())) {
            Map<String, String> change = new HashMap<>();
            change.put("old", interview.getScheduledAt().toString());
            change.put("new", request.getScheduledAt().toString());
            changedFields.put("Interview Date & Time", change);
        }

        if ((interview.getGoogleMeetLink() == null && request.getGoogleMeetLink() != null) ||
                (interview.getGoogleMeetLink() != null && !interview.getGoogleMeetLink().equals(request.getGoogleMeetLink()))) {
            Map<String, String> change = new HashMap<>();
            change.put("old", interview.getGoogleMeetLink() != null ? interview.getGoogleMeetLink() : "Not provided");
            change.put("new", request.getGoogleMeetLink() != null ? request.getGoogleMeetLink() : "Not provided");
            changedFields.put("Google Meet Link", change);
        }

        interview.setApplication(application);
        interview.setInterviewer(interviewer);
        interview.setScheduledAt(request.getScheduledAt());
        int round = 1;
        if (request.getRound() != null) {
            round = request.getRound();
        }
        interview.setRound(round);
        interview.setGoogleMeetLink(request.getGoogleMeetLink());

        Interview updatedInterview = interviewRepository.save(interview);

        // Send interview updated notification emails if there were changes
        if (!changedFields.isEmpty()) {
            try {
                interviewNotificationService.sendInterviewUpdatedEmails(updatedInterview, changedFields);
            } catch (Exception e) {
                logger.error("[InterviewService] Failed to send interview updated emails for interview: {} - {}", 
                        updatedInterview.getId(), e.getMessage());
                // Don't fail the interview update if email sending fails
            }
        }

        return InterviewResponse.fromEntity(updatedInterview);
    }

    public InterviewResponse updateStatus(Long id, InterviewStatus status) {
        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview", "id", id));

        interview.setStatus(status);
        return InterviewResponse.fromEntity(interviewRepository.save(interview));
    }

    public void delete(Long id) {
        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Interview", "id", id));

        // Preserve interview history and keep duplicate checks effective.
        interview.setStatus(InterviewStatus.CANCELLED);
        interviewRepository.save(interview);
    }
}
