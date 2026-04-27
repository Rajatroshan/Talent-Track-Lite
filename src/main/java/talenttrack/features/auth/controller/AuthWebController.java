package talenttrack.features.auth.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import lombok.RequiredArgsConstructor;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.features.user.service.UserService;
import talenttrack.shared.dto.RegisterRequest;

/**
 * Web Controller for Authentication Pages
 */
@Controller
@RequiredArgsConstructor
public class AuthWebController {
    private static final Logger logger = LoggerFactory.getLogger(AuthWebController.class);

    private final UserService userService;
    private final AppRoleRepository appRoleRepository;
    private final UserRepository userRepository;

    // ══════════════════════════════════════════════════════════
    //  LOGIN & REGISTER
    // ══════════════════════════════════════════════════════════

    @GetMapping("/login")
    public String loginPage() {
        logger.info("[AuthWebController] GET /login - Displaying login page");
        return "pages/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        logger.info("[AuthWebController] GET /register - Displaying registration page");
        model.addAttribute("registerRequest", new RegisterRequest());
        model.addAttribute("roles", appRoleRepository.findAll());
        return "pages/register";
    }

    @PostMapping("/register")
    public String handleRegister(@ModelAttribute("registerRequest") RegisterRequest request, RedirectAttributes ra) {
        logger.info("[AuthWebController] POST /register - Registration attempt for: {}", request.getEmail());
        try {
            userService.register(request);
            logger.info("[AuthWebController] Registration successful for: {}", request.getEmail());
            ra.addFlashAttribute("success", "Registration successful! Please login.");
            return "redirect:/login";
        } catch (Exception e) {
            logger.warn("[AuthWebController] Registration failed for {}: {}", request.getEmail(), e.getMessage());
            ra.addFlashAttribute("error", "Registration failed. Please check your details and try again.");
            return "redirect:/register";
        }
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
