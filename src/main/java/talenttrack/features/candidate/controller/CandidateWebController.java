package talenttrack.features.candidate.controller;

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
import talenttrack.features.candidate.service.CandidateService;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.shared.dto.CandidateRequest;
import talenttrack.shared.dto.CandidateResponse;
import talenttrack.shared.dto.PagedResponse;

/**
 * Web Controller for Candidate Management
 */
@Controller
@RequestMapping("/candidates")
@RequiredArgsConstructor
public class CandidateWebController {
    private static final Logger logger = LoggerFactory.getLogger(CandidateWebController.class);

    private final CandidateService candidateService;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  CANDIDATES - LIST & MANAGE
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String candidates(Model model, Authentication auth,
                             @RequestParam(required = false) String name,
                             @RequestParam(required = false) String email,
                             @RequestParam(required = false) String skill,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "6") int size) {

        setupLayout(model, auth, "Candidates — TalentTrack Lite", "pages/candidates :: content");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PagedResponse<CandidateResponse> result = candidateService.getAllPaged(name, email, skill, pageable);

        model.addAttribute("candidates", result.getContent());
        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("nameFilter", name);
        model.addAttribute("emailFilter", email);
        model.addAttribute("skillFilter", skill);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newCandidateForm(Model model, Authentication auth) {
        setupLayout(model, auth, "Add Candidate — TalentTrack Lite", "pages/candidates-new :: content");
        model.addAttribute("candidateRequest", new CandidateRequest());
        return "layouts/main";
    }

    @PostMapping("/new")
    public String createCandidate(@ModelAttribute("candidateRequest") CandidateRequest request,
                                  RedirectAttributes ra) {
        logger.info("[CandidateWebController] POST /candidates/new - Creating candidate: {}", request.getFullName());
        try {
            candidateService.create(request);
            logger.info("[CandidateWebController] Candidate created successfully");
            ra.addFlashAttribute("success", "Candidate created successfully.");
            return "redirect:/candidates";
        } catch (Exception e) {
            logger.warn("[CandidateWebController] Failed to create candidate: {}", e.getMessage());
            ra.addFlashAttribute("error", "Failed to create candidate. Please try again.");
            return "redirect:/candidates/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editCandidateForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[CandidateWebController] GET /candidates/{}/edit - Loading edit form", id);
        CandidateResponse candidate = candidateService.getById(id);
        setupLayout(model, auth, "Edit Candidate — TalentTrack Lite", "pages/candidates-edit :: content");
        
        CandidateRequest candidateRequest = new CandidateRequest();
        candidateRequest.setFullName(candidate.getFullName());
        candidateRequest.setEmail(candidate.getEmail());
        candidateRequest.setPhone(candidate.getPhone());
        candidateRequest.setSkills(candidate.getSkills());
        candidateRequest.setResumeUrl(candidate.getResumeUrl());
        
        model.addAttribute("candidateRequest", candidateRequest);
        model.addAttribute("candidateId", id);
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateCandidate(@PathVariable Long id,
                                  @ModelAttribute("candidateRequest") CandidateRequest request,
                                  RedirectAttributes ra) {
        logger.info("[CandidateWebController] POST /candidates/{}/edit - Updating candidate", id);
        try {
            candidateService.update(id, request);
            logger.info("[CandidateWebController] Candidate {} updated successfully", id);
            ra.addFlashAttribute("success", "Candidate updated successfully.");
        } catch (Exception e) {
            logger.warn("[CandidateWebController] Failed to update candidate {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update candidate. Please try again.");
        }
        return "redirect:/candidates/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteCandidate(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[CandidateWebController] POST /candidates/{}/delete - Deleting candidate", id);
        try {
            candidateService.delete(id);
            logger.info("[CandidateWebController] Candidate {} deleted successfully", id);
            ra.addFlashAttribute("success", "Candidate deleted successfully.");
        } catch (Exception e) {
            logger.warn("[CandidateWebController] Failed to delete candidate {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to delete candidate. Please try again.");
        }
        return "redirect:/candidates";
    }

    @GetMapping("/{id}")
    public String candidateDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[CandidateWebController] GET /candidates/{} - Fetching candidate details", id);
        CandidateResponse candidate = candidateService.getById(id);
        setupLayout(model, auth, "Candidate Details — TalentTrack Lite", "pages/candidate-details :: content");
        model.addAttribute("candidate", candidate);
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
