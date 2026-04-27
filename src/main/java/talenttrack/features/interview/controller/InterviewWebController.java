package talenttrack.features.interview.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
import talenttrack.features.application.service.ApplicationService;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.interview.service.InterviewService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.features.user.service.UserService;
import talenttrack.shared.dto.InterviewRequest;
import talenttrack.shared.dto.InterviewResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.model.enums.InterviewStatus;

/**
 * Web Controller for Interview Management
 */
@Controller
@RequestMapping("/interviews")
@RequiredArgsConstructor
public class InterviewWebController {
    private static final Logger logger = LoggerFactory.getLogger(InterviewWebController.class);
    private static final DateTimeFormatter DATETIME_LOCAL_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final InterviewService interviewService;
    private final ApplicationService applicationService;
    private final UserService userService;
    private final AppRoleRepository appRoleRepository;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  INTERVIEWS - LIST & MANAGE
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String interviews(Model model, Authentication auth,
                             @RequestParam(required = false) String status,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "6") int size) {
        setupLayout(model, auth, "Interviews — TalentTrack Lite", "pages/interviews :: content");

        InterviewStatus intStatus = null;
        if (status != null && !status.isEmpty()) {
            try {
                intStatus = InterviewStatus.valueOf(status);
            } catch (Exception ignored) {}
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "scheduledAt"));
        PagedResponse<InterviewResponse> result = interviewService.getAllPaged(intStatus, pageable);

        model.addAttribute("interviews", result.getContent());
        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("statusFilter", status);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newInterviewForm(Model model, Authentication auth) {
        setupLayout(model, auth, "Schedule Interview — TalentTrack Lite", "pages/interviews-new :: content");
        model.addAttribute("interviewRequest", new InterviewRequest());
        model.addAttribute("applications", applicationService.getAll());
        var interviewerRole = appRoleRepository.findByName("INTERVIEWER")
                .orElseThrow(() -> new IllegalArgumentException("INTERVIEWER role not found"));
        model.addAttribute("interviewers", userService.getUsersByRole(interviewerRole));
        model.addAttribute("minInterviewDateTime", LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.MINUTES).format(DATETIME_LOCAL_FORMATTER));
        return "layouts/main";
    }

    @PostMapping("/new")
    public String scheduleInterview(@ModelAttribute("interviewRequest") InterviewRequest request,
                                    RedirectAttributes ra) {
        logger.info("[InterviewWebController] POST /interviews/new - Scheduling interview for application ID: {}", request.getApplicationId());
        try {
            interviewService.schedule(request);
            logger.info("[InterviewWebController] Interview scheduled successfully");
            ra.addFlashAttribute("success", "Interview scheduled successfully.");
            return "redirect:/interviews";
        } catch (Exception e) {
            logger.warn("[InterviewWebController] Failed to schedule interview: {}", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/interviews/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editInterviewForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[InterviewWebController] GET /interviews/{}/edit - Loading edit form", id);
        InterviewResponse interview = interviewService.getById(id);
        setupLayout(model, auth, "Edit Interview — TalentTrack Lite", "pages/interviews-edit :: content");
        
        InterviewRequest interviewRequest = new InterviewRequest();
        interviewRequest.setApplicationId(interview.getApplicationId());
        interviewRequest.setInterviewerId(interview.getInterviewerId());
        interviewRequest.setScheduledAt(interview.getScheduledAt());
        interviewRequest.setRound(interview.getRound());
        
        model.addAttribute("interviewRequest", interviewRequest);
        model.addAttribute("interviewId", id);
        model.addAttribute("applications", applicationService.getAll());
        var interviewerRole = appRoleRepository.findByName("INTERVIEWER")
                .orElseThrow(() -> new IllegalArgumentException("INTERVIEWER role not found"));
        model.addAttribute("interviewers", userService.getUsersByRole(interviewerRole));
        model.addAttribute("minInterviewDateTime", LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.MINUTES).format(DATETIME_LOCAL_FORMATTER));
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateInterview(@PathVariable Long id,
                                  @ModelAttribute("interviewRequest") InterviewRequest request,
                                  RedirectAttributes ra) {
        logger.info("[InterviewWebController] POST /interviews/{}/edit - Updating interview", id);
        try {
            interviewService.update(id, request);
            logger.info("[InterviewWebController] Interview {} updated successfully", id);
            ra.addFlashAttribute("success", "Interview updated successfully.");
        } catch (Exception e) {
            logger.warn("[InterviewWebController] Failed to update interview {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/interviews/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteInterview(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[InterviewWebController] POST /interviews/{}/delete - Cancelling interview", id);
        try {
            interviewService.delete(id);
            logger.info("[InterviewWebController] Interview {} cancelled successfully", id);
            ra.addFlashAttribute("success", "Interview cancelled successfully.");
        } catch (Exception e) {
            logger.warn("[InterviewWebController] Failed to cancel interview {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to cancel interview. Please try again.");
        }
        return "redirect:/interviews";
    }

    @GetMapping("/{id}")
    public String interviewDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[InterviewWebController] GET /interviews/{} - Fetching interview details", id);
        InterviewResponse interview = interviewService.getById(id);
        setupLayout(model, auth, "Interview Details — TalentTrack Lite", "pages/interview-details :: content");
        model.addAttribute("interview", interview);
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
