package talenttrack.features.feedback.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import talenttrack.features.feedback.service.FeedbackService;
import talenttrack.features.interview.service.InterviewService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.FeedbackRequest;
import talenttrack.shared.dto.FeedbackResponse;
import talenttrack.shared.dto.InterviewResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.model.enums.FeedbackVerdict;

/**
 * Web Controller for Feedback Management
 */
@Controller
@RequestMapping("/feedback")
@RequiredArgsConstructor
public class FeedbackWebController {
    private static final Logger logger = LoggerFactory.getLogger(FeedbackWebController.class);

    private final FeedbackService feedbackService;
    private final InterviewService interviewService;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  FEEDBACK - LIST & MANAGE
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String feedback(Model model, Authentication auth,
                           @RequestParam(required = false) String verdict,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "6") int size) {
        setupLayout(model, auth, "Feedback — TalentTrack Lite", "pages/feedback :: content");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PagedResponse<FeedbackResponse> result = feedbackService.getAllPaged(pageable);

        if (verdict != null && !verdict.isEmpty()) {
            try {
                FeedbackVerdict fv = FeedbackVerdict.valueOf(verdict);
                var filteredContent = result.getContent().stream()
                        .filter(f -> f.getVerdict() == fv)
                        .toList();
                model.addAttribute("feedbacks", filteredContent);
            } catch (Exception ignored) {
                model.addAttribute("feedbacks", result.getContent());
            }
        } else {
            model.addAttribute("feedbacks", result.getContent());
        }

        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("verdictFilter", verdict);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newFeedbackForm(Model model, Authentication auth) {
        setupLayout(model, auth, "Submit Feedback — TalentTrack Lite", "pages/feedback-new :: content");
        model.addAttribute("feedbackRequest", new FeedbackRequest());
        boolean isInterviewer = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_INTERVIEWER"));
        
        List<InterviewResponse> dropdownInterviews;
        if (isInterviewer && auth != null) {
            dropdownInterviews = userRepository.findByEmail(auth.getName())
                    .map(user -> interviewService.getByInterviewer(user.getId()))
                    .orElseGet(interviewService::getAll);
        } else {
            dropdownInterviews = interviewService.getAll();
        }
        model.addAttribute("interviews", dropdownInterviews);
        return "layouts/main";
    }

    @PostMapping("/new")
    public String submitFeedback(@ModelAttribute("feedbackRequest") FeedbackRequest request,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        logger.info("[FeedbackWebController] POST /feedback/new - Submitting feedback for interview ID: {}", request.getInterviewId());
        try {
            if (auth == null) {
                ra.addFlashAttribute("error", "Please login to submit feedback.");
                return "redirect:/login";
            }

            String email = auth.getName();
            Long givenById = userRepository.findByEmail(email)
                    .map(user -> user.getId())
                    .orElseThrow(() -> new IllegalStateException("Unable to resolve logged-in user."));

            feedbackService.create(request, givenById);
            logger.info("[FeedbackWebController] Feedback submitted successfully");
            ra.addFlashAttribute("success", "Feedback submitted successfully.");
            return "redirect:/feedback";
        } catch (Exception e) {
            logger.warn("[FeedbackWebController] Failed to submit feedback: {}", e.getMessage());
            ra.addFlashAttribute("error", "Failed to submit feedback. Please try again.");
            return "redirect:/feedback/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editFeedbackForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[FeedbackWebController] GET /feedback/{}/edit - Loading edit form", id);
        FeedbackResponse feedback = feedbackService.getById(id);
        setupLayout(model, auth, "Edit Feedback — TalentTrack Lite", "pages/feedback-edit :: content");
        
        FeedbackRequest feedbackRequest = new FeedbackRequest();
        feedbackRequest.setInterviewId(feedback.getInterviewId());
        feedbackRequest.setRating(feedback.getRating());
        feedbackRequest.setVerdict(feedback.getVerdict());
        feedbackRequest.setComments(feedback.getComments());
        
        model.addAttribute("feedbackRequest", feedbackRequest);
        model.addAttribute("feedbackId", id);
        model.addAttribute("interviews", interviewService.getAll());
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateFeedback(@PathVariable Long id,
                                 @ModelAttribute("feedbackRequest") FeedbackRequest request,
                                 RedirectAttributes ra) {
        logger.info("[FeedbackWebController] POST /feedback/{}/edit - Updating feedback", id);
        try {
            feedbackService.update(id, request);
            logger.info("[FeedbackWebController] Feedback {} updated successfully", id);
            ra.addFlashAttribute("success", "Feedback updated successfully.");
        } catch (Exception e) {
            logger.warn("[FeedbackWebController] Failed to update feedback {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update feedback. Please try again.");
        }
        return "redirect:/feedback/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteFeedback(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[FeedbackWebController] POST /feedback/{}/delete - Deleting feedback", id);
        try {
            feedbackService.delete(id);
            logger.info("[FeedbackWebController] Feedback {} deleted successfully", id);
            ra.addFlashAttribute("success", "Feedback deleted successfully.");
        } catch (Exception e) {
            logger.warn("[FeedbackWebController] Failed to delete feedback {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to delete feedback. Please try again.");
        }
        return "redirect:/feedback";
    }

    @GetMapping("/{id}")
    public String feedbackDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[FeedbackWebController] GET /feedback/{} - Fetching feedback details", id);
        FeedbackResponse fb = feedbackService.getById(id);
        setupLayout(model, auth, "Feedback Details — TalentTrack Lite", "pages/feedback-details :: content");
        model.addAttribute("feedback", fb);
        return "layouts/main";
    }

    // ══════════════════════════════════════════════════════════
    //  SHARED LAYOUT SETUP
    // ══════════════════════════════════════════════════════════

    private void setupLayout(Model model, Authentication auth, String title, String contentFragment) {
        model.addAttribute("pageTitle", title);
        model.addAttribute("contentFragment", contentFragment);

        if (auth != null) {
            String email = auth.getName();
            String role = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .findFirst()
                    .map(r -> r.replace("ROLE_", ""))
                    .orElse("User");

            model.addAttribute("userRole", role);
            model.addAttribute("userInitial", email.substring(0, 1).toUpperCase());

            userRepository.findByEmail(email).ifPresent(user ->
                    model.addAttribute("userFullName", user.getFullName())
            );
        }
    }
}
