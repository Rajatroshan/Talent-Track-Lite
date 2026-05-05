package talenttrack.features.feedback.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import talenttrack.features.feedback.model.Feedback;
import talenttrack.features.feedback.repository.FeedbackRepository;
import talenttrack.features.interview.model.Interview;
import talenttrack.features.interview.repository.InterviewRepository;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.FeedbackRequest;
import talenttrack.shared.dto.FeedbackResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.model.enums.InterviewStatus;

@Service
@RequiredArgsConstructor
@Transactional
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final InterviewRepository interviewRepository;
    private final UserRepository userRepository;

    public FeedbackResponse create(FeedbackRequest request, Long userId) {
        Interview interview = interviewRepository.findById(request.getInterviewId())
                .orElseThrow(() -> new ResourceNotFoundException("Interview", "id", request.getInterviewId()));

        // Temporarily accept feedback even for scheduled interviews logic-wise.
        
        if (interview.getStatus() != InterviewStatus.COMPLETED && interview.getStatus() != InterviewStatus.SCHEDULED) {
            throw new IllegalStateException("Feedback can only be given for scheduled or completed interviews");
        }

        User givenBy = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Feedback feedback = Feedback.builder()
                .interview(interview)
                .givenBy(givenBy)
                .rating(request.getRating())
                .verdict(request.getVerdict())
                .comments(request.getComments())
                .build();

        // Update application status based on feedback verdict
        talenttrack.features.application.model.Application app = interview.getApplication();
        if (request.getVerdict() == talenttrack.shared.model.enums.FeedbackVerdict.STRONG_YES || 
            request.getVerdict() == talenttrack.shared.model.enums.FeedbackVerdict.YES) {
            app.setStatus(talenttrack.shared.model.enums.ApplicationStatus.OFFERED);
            interview.setStatus(InterviewStatus.COMPLETED);
        } else if (request.getVerdict() == talenttrack.shared.model.enums.FeedbackVerdict.NO || 
                   request.getVerdict() == talenttrack.shared.model.enums.FeedbackVerdict.STRONG_NO) {
            app.setStatus(talenttrack.shared.model.enums.ApplicationStatus.REJECTED);
            interview.setStatus(InterviewStatus.COMPLETED);
        } else {
            // For MAYBE verdict, keep application in INTERVIEWING status but mark interview as completed
            interview.setStatus(InterviewStatus.COMPLETED);
        }

        // Save feedback and ensure interview is updated
        Feedback savedFeedback = feedbackRepository.save(feedback);
        interviewRepository.save(interview);
        
        return FeedbackResponse.fromEntity(savedFeedback);
    }

    @Transactional(readOnly = true)
    public FeedbackResponse getById(Long id) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback", "id", id));
        return FeedbackResponse.fromEntity(feedback);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> getAll() {
        return feedbackRepository.findAll().stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<FeedbackResponse> getAllPaged(Pageable pageable) {
        Page<Feedback> page = feedbackRepository.findAll(pageable);
        return PagedResponse.from(page, FeedbackResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> getByInterview(Long interviewId) {
        return feedbackRepository.findByInterviewId(interviewId).stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> getByUser(Long userId) {
        return feedbackRepository.findByGivenById(userId).stream()
                .map(FeedbackResponse::fromEntity)
                .toList();
    }

    public FeedbackResponse update(Long id, FeedbackRequest request) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback", "id", id));

        feedback.setRating(request.getRating());
        feedback.setVerdict(request.getVerdict());
        feedback.setComments(request.getComments());

        return FeedbackResponse.fromEntity(feedbackRepository.save(feedback));
    }

    public void delete(Long id) {
        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback", "id", id));
        feedbackRepository.delete(feedback);
    }
}
