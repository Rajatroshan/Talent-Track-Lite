package talenttrack.features.dashboard.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import lombok.RequiredArgsConstructor;
import talenttrack.features.application.service.ApplicationService;
import talenttrack.features.candidate.service.CandidateService;
import talenttrack.features.feedback.service.FeedbackService;
import talenttrack.features.interview.service.InterviewService;
import talenttrack.features.job.service.JobService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.ApplicationResponse;
import talenttrack.shared.dto.InterviewResponse;
import talenttrack.shared.model.enums.ApplicationStatus;

/**
 * Web Controller for Dashboard & Reports
 */
@Controller
@RequiredArgsConstructor
public class DashboardWebController {
    private static final Logger logger = LoggerFactory.getLogger(DashboardWebController.class);

    private final JobService jobService;
    private final CandidateService candidateService;
    private final ApplicationService applicationService;
    private final InterviewService interviewService;
    private final FeedbackService feedbackService;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  DASHBOARD
    // ══════════════════════════════════════════════════════════

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model, Authentication auth) {
        setupLayout(model, auth, "Dashboard — TalentTrack Lite", "pages/dashboard :: content");

        // Stat counts
        model.addAttribute("totalJobs", jobService.getAll().size());
        model.addAttribute("totalCandidates", candidateService.getAll().size());
        model.addAttribute("totalApplications", applicationService.getAll().size());

        boolean isInterviewer = false;
        Long userId = null;
        if (auth != null) {
            isInterviewer = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_INTERVIEWER"));
            userId = userRepository.findByEmail(auth.getName()).map(talenttrack.features.user.model.User::getId).orElse(null);
        }

        // Today's interviews
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        List<InterviewResponse> todayInterviews = interviewService.getByDateRange(startOfDay, endOfDay);
        
        if (isInterviewer && userId != null) {
            final Long currentUserId = userId; // effectively final for lambda
            todayInterviews = todayInterviews.stream()
                .filter(i -> currentUserId.equals(i.getInterviewerId()))
                .toList();
            model.addAttribute("totalJobs", 0);
            model.addAttribute("totalCandidates", 0);
            model.addAttribute("totalApplications", 0);
        }

        model.addAttribute("interviewsToday", todayInterviews.size());
        model.addAttribute("todayInterviews", todayInterviews);

        // Application status counts
        model.addAttribute("appliedCount", applicationService.countByStatus(ApplicationStatus.APPLIED));
        model.addAttribute("shortlistedCount", applicationService.countByStatus(ApplicationStatus.SHORTLISTED));
        model.addAttribute("interviewingCount", applicationService.countByStatus(ApplicationStatus.INTERVIEWING));
        model.addAttribute("offeredCount", applicationService.countByStatus(ApplicationStatus.OFFERED));
        model.addAttribute("rejectedCount", applicationService.countByStatus(ApplicationStatus.REJECTED));
        model.addAttribute("hiredCount", applicationService.countByStatus(ApplicationStatus.HIRED));

        // Recent applications
        List<ApplicationResponse> recentApps = applicationService.getRecent();
        model.addAttribute("recentApplications", recentApps);

        // User name for welcome message
        if (auth != null) {
            userRepository.findByEmail(auth.getName()).ifPresent(user ->
                    model.addAttribute("userName", user.getFullName().split(" ")[0])
            );
        }

        return "layouts/main";
    }

    // ══════════════════════════════════════════════════════════
    //  REPORTS (ADMIN ONLY)
    // ══════════════════════════════════════════════════════════

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/reports")
    public String reports(Model model, Authentication auth) {
        logger.info("[DashboardWebController] GET /reports - Fetching reports");
        setupLayout(model, auth, "Reports & Analytics — TalentTrack Lite", "pages/reports :: content");

        // Counts
        long totalJobs = jobService.getAll().size();
        long totalApps = applicationService.getAll().size();
        long totalInterviews = interviewService.getAll().size();
        long totalFeedback = feedbackService.getAll().size();
        long totalCandidates = candidateService.getAll().size();

        model.addAttribute("jobsCount", totalJobs);
        model.addAttribute("appsCount", totalApps);
        model.addAttribute("interviewsCount", totalInterviews);
        model.addAttribute("feedbackCount", totalFeedback);
        model.addAttribute("candidatesCount", totalCandidates);

        // Status breakdowns
        long applied = applicationService.countByStatus(ApplicationStatus.APPLIED);
        long shortlisted = applicationService.countByStatus(ApplicationStatus.SHORTLISTED);
        long interviewing = applicationService.countByStatus(ApplicationStatus.INTERVIEWING);
        long offered = applicationService.countByStatus(ApplicationStatus.OFFERED);
        long rejected = applicationService.countByStatus(ApplicationStatus.REJECTED);
        long hired = applicationService.countByStatus(ApplicationStatus.HIRED);

        model.addAttribute("appliedCount", applied);
        model.addAttribute("shortlistedCount", shortlisted);
        model.addAttribute("interviewingCount", interviewing);
        model.addAttribute("offeredCount", offered);
        model.addAttribute("rejectedCount", rejected);
        model.addAttribute("hiredCount", hired);

        // Percentages for progress bars (avoid division by zero)
        model.addAttribute("interviewPct", totalApps > 0 ? (interviewing * 100 / totalApps) : 0);
        model.addAttribute("offerPct", totalApps > 0 ? ((offered + hired) * 100 / totalApps) : 0);
        model.addAttribute("rejectPct", totalApps > 0 ? (rejected * 100 / totalApps) : 0);

        logger.info("[DashboardWebController] Reports data prepared successfully");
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
