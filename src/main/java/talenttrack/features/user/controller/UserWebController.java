package talenttrack.features.user.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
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
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.features.user.service.UserService;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.dto.UserRequest;
import talenttrack.shared.dto.UserResponse;

/**
 * Web Controller for User Management (ADMIN only)
 */
@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserWebController {
    private static final Logger logger = LoggerFactory.getLogger(UserWebController.class);

    private final UserService userService;
    private final UserRepository userRepository;
    private final AppRoleRepository roleRepository;

    // ══════════════════════════════════════════════════════════
    //  USERS - LIST & MANAGE (ADMIN ONLY)
    // ══════════════════════════════════════════════════════════

    @GetMapping
    public String users(Model model, Authentication auth,
                        @RequestParam(required = false) String name,
                        @RequestParam(required = false) String email,
                        @RequestParam(required = false) String role,
                        @RequestParam(required = false) String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "6") int size) {

        logger.info("[UserWebController] GET /users - Fetching users with filters (page: {}, size: {}, name: {}, email: {}, role: {}, status: {})",
                page, size, name, email, role, status);
        
        setupLayout(model, auth, "Users — TalentTrack Lite", "pages/users :: content");

        Boolean activeStatus = null;
        if (status != null && !status.isEmpty()) {
            activeStatus = "active".equalsIgnoreCase(status);
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        PagedResponse<UserResponse> result = userService.getAllPagedFiltered(name, email, role, activeStatus, pageable);

        model.addAttribute("users", result.getContent());
        model.addAttribute("currentPage", result.getPage());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("totalElements", result.getTotalElements());
        model.addAttribute("nameFilter", name);
        model.addAttribute("emailFilter", email);
        model.addAttribute("roleFilter", role);
        model.addAttribute("statusFilter", status);

        return "layouts/main";
    }

    @GetMapping("/new")
    public String newUserForm(Model model, Authentication auth) {
        logger.info("[UserWebController] GET /users/new - Displaying new user form");
        setupLayout(model, auth, "Add User — TalentTrack Lite", "pages/users-new :: content");
        model.addAttribute("userRequest", new UserRequest());
        return "layouts/main";
    }

    @PostMapping("/new")
    public String createUser(@ModelAttribute("userRequest") UserRequest request, RedirectAttributes ra) {
        logger.info("[UserWebController] POST /users/new - Creating user: {}", request.getEmail());
        try {
            userService.createUser(request);
            logger.info("[UserWebController] User created successfully");
            ra.addFlashAttribute("success", "User created successfully.");
            return "redirect:/users";
        } catch (Exception e) {
            logger.warn("[UserWebController] Failed to create user: {}", e.getMessage());
            ra.addFlashAttribute("error", "Failed to create user. Please try again.");
            return "redirect:/users/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[UserWebController] GET /users/{}/edit - Loading edit form", id);
        UserResponse user = userService.getById(id);
        setupLayout(model, auth, "Edit User — TalentTrack Lite", "pages/users-edit :: content");
        
        UserRequest userRequest = new UserRequest();
        userRequest.setFullName(user.getFullName());
        userRequest.setEmail(user.getEmail());
        userRequest.setRole(user.getRole());
        
        model.addAttribute("userRequest", userRequest);
        model.addAttribute("userId", id);
        model.addAttribute("roles", roleRepository.findAll());
        return "layouts/main";
    }

    @PostMapping("/{id}/edit")
    public String updateUser(@PathVariable Long id, @ModelAttribute("userRequest") UserRequest request, RedirectAttributes ra) {
        logger.info("[UserWebController] POST /users/{}/edit - Updating user", id);
        try {
            userService.update(id, request);
            logger.info("[UserWebController] User {} updated successfully", id);
            ra.addFlashAttribute("success", "User updated successfully.");
        } catch (Exception e) {
            logger.warn("[UserWebController] Failed to update user {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update user. Please try again.");
        }
        return "redirect:/users/" + id;
    }

    @GetMapping("/{id}")
    public String userDetails(@PathVariable Long id, Model model, Authentication auth) {
        logger.info("[UserWebController] GET /users/{} - Fetching user details", id);
        UserResponse user = userService.getById(id);
        setupLayout(model, auth, "User Details — TalentTrack Lite", "pages/users-details :: content");
        model.addAttribute("user", user);
        return "layouts/main";
    }

    @PostMapping("/{id}/toggle")
    public String toggleUserStatus(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[UserWebController] POST /users/{}/toggle - Toggling user status", id);
        try {
            userService.toggleUserStatus(id);
            logger.info("[UserWebController] User {} status toggled successfully", id);
            ra.addFlashAttribute("success", "User status updated successfully.");
        } catch (Exception e) {
            logger.warn("[UserWebController] Failed to toggle user {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to update user status. Please try again.");
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        logger.info("[UserWebController] POST /users/{}/delete - Deleting user", id);
        try {
            userService.deleteUser(id);
            logger.info("[UserWebController] User {} deactivated successfully", id);
            ra.addFlashAttribute("success", "User deactivated successfully.");
        } catch (Exception e) {
            logger.warn("[UserWebController] Failed to delete user {}: {}", id, e.getMessage());
            ra.addFlashAttribute("error", "Failed to delete user. Please try again.");
        }
        return "redirect:/users";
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
