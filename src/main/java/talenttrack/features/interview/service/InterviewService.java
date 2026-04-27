package talenttrack.features.interview.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.HashMap;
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

        Interview interview = Interview.builder()
                .application(application)
                .interviewer(interviewer)
                .scheduledAt(request.getScheduledAt())
                .round(request.getRound() != null ? request.getRound() : 1)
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
        interview.setRound(request.getRound() != null ? request.getRound() : 1);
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
        interviewRepository.delete(interview);
    }
}
