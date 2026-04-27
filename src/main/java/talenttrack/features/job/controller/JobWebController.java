package talenttrack.features.job.controller;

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
import talenttrack.features.job.service.JobService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.JobRequest;
import talenttrack.shared.dto.JobResponse;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.model.enums.JobStatus;

/**
 * Web Controller for Job Management
 */
@Controller
@RequestMapping("/jobs")
@RequiredArgsConstructor
public class JobWebController {
    private static final Logger logger = LoggerFactory.getLogger(JobWebController.class);

    private final JobService jobService;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  JOBS - LIST & MANAGE
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String jobs(Model model, Authentication auth,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String department,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "6") int size) {

        setupLayout(model, auth, "Jobs — TalentTrack Lite", "pages/jobs :: content");

        JobStatus jobStatus = null;
        if (status != null && !status.isEmpty()) {
            try { jobStatus = JobStatus.valueOf(status); } catch (Exception ignored) {}
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PagedResponse<JobResponse> result = jobService.getAllPaged(keyword, jobStatus, department, null, null, pageable);

        model.addAttribute("jobs", result.getContent());
        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("statusFilter", status);
        model.addAttribute("departmentFilter", department);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newJobForm(Model model, Authentication auth) {
        setupLayout(model, auth, "Add Job — TalentTrack Lite", "pages/jobs-new :: content");
        model.addAttribute("jobRequest", new JobRequest());
        model.addAttribute("jobStatuses", JobStatus.values());
        return "layouts/main";
    }

    @PostMapping("/new")
    public String createJob(@ModelAttribute("jobRequest") JobRequest request,
                            Authentication auth,
                            RedirectAttributes ra) {
        logger.info("[JobWebController] POST /jobs/new - Creating job: {}", request.getTitle());
        try {
            if (auth == null) {
                ra.addFlashAttribute("error", "Please login to create a job.");
                return "redirect:/login";
            }

            Long userId = userRepository.findByEmail(auth.getName())
                    .map(user -> user.getId())
                    .orElseThrow(() -> new IllegalStateException("Unable to resolve logged-in user."));

            jobService.create(request, userId);
            logger.info("[JobWebController] Job created successfully");
            ra.addFlashAttribute("success", "Job created successfully.");
            return "redirect:/jobs";
        } catch (Exception e) {
            logger.warn("[JobWebController] Failed to create job: {}", e.getMessage());
            ra.addFlashAttribute("error", "Failed to create job. Please try again.");
            return "redirect:/jobs/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editJobForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[JobWebController] GET /jobs/{}/edit - Loading edit form", id);
        JobResponse job = jobService.getById(id);
        setupLayout(model, auth, "Edit Job — TalentTrack Lite", "pages/jobs-edit :: content");
        
        JobRequest jobRequest = new JobRequest();
        jobRequest.setTitle(job.getTitle());
        jobRequest.setDescription(job.getDescription());
        jobRequest.setLocation(job.getLocation());
        jobRequest.setDepartment(job.getDepartment());
        jobRequest.setStatus(job.getStatus());
        
        model.addAttribute("jobRequest", jobRequest);
        model.addAttribute("jobId", id);
        model.addAttribute("jobStatuses", JobStatus.values());
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateJob(@PathVariable Long id,
                            @ModelAttribute("jobRequest") JobRequest request,
                            RedirectAttributes ra) {
        logger.info("[JobWebController] POST /jobs/{}/edit - Updating job", id);
        try {
            jobService.update(id, request);
            logger.info("[JobWebController] Job {} updated successfully", id);
            ra.addFlashAttribute("success", "Job updated successfully.");
        } catch (Exception e) {
            logger.warn("[JobWebController] Failed to update job {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update job. Please try again.");
        }
        return "redirect:/jobs/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteJob(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[JobWebController] POST /jobs/{}/delete - Deleting job", id);
        try {
            jobService.delete(id);
            logger.info("[JobWebController] Job {} deleted successfully", id);
            ra.addFlashAttribute("success", "Job deleted successfully.");
        } catch (Exception e) {
            logger.warn("[JobWebController] Failed to delete job {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to delete job. Please try again.");
        }
        return "redirect:/jobs";
    }

    @GetMapping("/{id}")
    public String jobDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[JobWebController] GET /jobs/{} - Fetching job details", id);
        JobResponse job = jobService.getById(id);
        setupLayout(model, auth, "Job Details — TalentTrack Lite", "pages/job-details :: content");
        model.addAttribute("job", job);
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
