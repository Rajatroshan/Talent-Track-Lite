package talenttrack.features.application.controller;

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
import talenttrack.features.candidate.service.CandidateService;
import talenttrack.features.job.service.JobService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.ApplicationRequest;
import talenttrack.shared.dto.ApplicationResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.exception.DuplicateResourceException;
import talenttrack.shared.model.enums.ApplicationStatus;

/**
 * Web Controller for Application Management
 */
@Controller
@RequestMapping("/applications")
@RequiredArgsConstructor
public class ApplicationWebController {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationWebController.class);

    private final ApplicationService applicationService;
    private final CandidateService candidateService;
    private final JobService jobService;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  APPLICATIONS - LIST & MANAGE
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String applications(Model model, Authentication auth,
                               @RequestParam(required = false) String status,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "6") int size) {
        setupLayout(model, auth, "Applications — TalentTrack Lite", "pages/applications :: content");

        ApplicationStatus appStatus = null;
        if (status != null && !status.isEmpty()) {
            try {
                appStatus = ApplicationStatus.valueOf(status);
            } catch (Exception ignored) {}
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "appliedAt"));
        PagedResponse<ApplicationResponse> result = applicationService.getAllPaged(appStatus, pageable);

        model.addAttribute("applications", result.getContent());
        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("statusFilter", status);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newApplicationForm(Model model, Authentication auth) {
        setupLayout(model, auth, "Assign Candidate — TalentTrack Lite", "pages/applications-new :: content");
        model.addAttribute("applicationRequest", new ApplicationRequest());
        model.addAttribute("candidates", candidateService.getAll());
        model.addAttribute("jobs", jobService.getAll());
        return "layouts/main";
    }

    @PostMapping("/new")
    public String createApplication(@ModelAttribute("applicationRequest") ApplicationRequest request,
                                   RedirectAttributes ra) {
        logger.info("[ApplicationWebController] POST /applications/new - Creating application for Job ID: {}, Candidate ID: {}", request.getJobId(), request.getCandidateId());

        try {
            applicationService.create(request);
            logger.info("[ApplicationWebController] Application created successfully");
            ra.addFlashAttribute("success", "Application created successfully.");
            return "redirect:/applications";
        } catch (DuplicateResourceException e) {
            logger.warn("[ApplicationWebController] Duplicate application submission: {}", e.getMessage());
            ra.addFlashAttribute("error", "Candidate has already applied to this job.");
            return "redirect:/applications/new";
        } catch (IllegalStateException e) {
            logger.warn("[ApplicationWebController] Invalid application submission: {}", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/applications/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editApplicationForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[ApplicationWebController] GET /applications/{}/edit - Loading edit form", id);
        ApplicationResponse application = applicationService.getById(id);
        setupLayout(model, auth, "Edit Application — TalentTrack Lite", "pages/applications-edit :: content");
        
        ApplicationRequest applicationRequest = new ApplicationRequest();
        applicationRequest.setJobId(application.getJobId());
        applicationRequest.setCandidateId(application.getCandidateId());
        
        model.addAttribute("applicationRequest", applicationRequest);
        model.addAttribute("applicationId", id);
        model.addAttribute("jobs", jobService.getAll());
        model.addAttribute("candidates", candidateService.getAll());
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateApplication(@PathVariable Long id,
                                   @ModelAttribute("applicationRequest") ApplicationRequest request,
                                   RedirectAttributes ra) {
        logger.info("[ApplicationWebController] POST /applications/{}/edit - Updating application", id);
        try {
            applicationService.update(id, request);
            logger.info("[ApplicationWebController] Application {} updated successfully", id);
            ra.addFlashAttribute("success", "Application updated successfully.");
        } catch (Exception e) {
            logger.warn("[ApplicationWebController] Failed to update application {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update application. Please try again.");
        }
        return "redirect:/applications/" + id;
    }

    @PostMapping("/{id}/status")
    public String updateApplicationStatus(@PathVariable Long id,
                                          @RequestParam ApplicationStatus status,
                                          RedirectAttributes ra) {
        logger.info("[ApplicationWebController] POST /applications/{}/status - Updating status to: {}", id, status);
        try {
            applicationService.updateStatus(id, status);
            logger.info("[ApplicationWebController] Application {} status updated to: {}", id, status);
            ra.addFlashAttribute("success", "Application status updated successfully.");
        } catch (Exception e) {
            logger.warn("[ApplicationWebController] Failed to update application {} status: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update application status. Please try again.");
        }
        return "redirect:/applications";
    }

    @PostMapping("/{id}/delete")
    public String deleteApplication(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[ApplicationWebController] POST /applications/{}/delete - Deleting application", id);
        try {
            applicationService.delete(id);
            logger.info("[ApplicationWebController] Application {} deleted successfully", id);
            ra.addFlashAttribute("success", "Application deleted successfully.");
        } catch (Exception e) {
            logger.warn("[ApplicationWebController] Failed to delete application {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to delete application. Please try again.");
        }
        return "redirect:/applications";
    }

    @GetMapping("/{id}")
    public String applicationDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[ApplicationWebController] GET /applications/{} - Fetching application details", id);
        ApplicationResponse app = applicationService.getById(id);
        setupLayout(model, auth, "Application Details — TalentTrack Lite", "pages/application-details :: content");
        model.addAttribute("app", app);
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
