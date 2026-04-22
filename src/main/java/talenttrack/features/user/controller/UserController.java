package talenttrack.features.user.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.user.service.UserService;
import talenttrack.shared.dto.UserRequest;
import talenttrack.shared.dto.UserResponse;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Users", description = "User management (ADMIN only)")
public class UserController {
    private static final Logger logger = LoggerFactory.getLogger(UserController.class);
    private final UserService userService;
    private final AppRoleRepository appRoleRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @Operation(summary = "Create a user", description = "Creates a new user account. Requires ADMIN role.")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        logger.info("[UserController] POST /api/users - Creating new user: {}", request.getEmail());
        UserResponse response = userService.createUser(request);
        logger.info("[UserController] User created successfully - ID: {}, Email: {}", response.getId(), response.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    @Operation(summary = "List all users", description = "Returns all registered users across all roles")
    public ResponseEntity<List<UserResponse>> getAll() {
        logger.info("[UserController] GET /api/users - Fetching all users");
        List<UserResponse> users = userService.getAllUsers();
        logger.info("[UserController] Successfully fetched {} users", users.size());
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<UserResponse> getById(@PathVariable Long id) {
        logger.info("[UserController] GET /api/users/{} - Fetching user by ID", id);
        UserResponse user = userService.getById(id);
        logger.info("[UserController] Successfully fetched user: {}", user.getEmail());
        return ResponseEntity.ok(user);
    }

    @GetMapping("/role/{role}")
    @Operation(summary = "List users by role", description = "Filter users by ADMIN, RECRUITER, or INTERVIEWER")
    public ResponseEntity<List<UserResponse>> getByRole(@PathVariable String role) {
        var appRole = appRoleRepository.findByName(role)
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + role));
        return ResponseEntity.ok(userService.getUsersByRole(appRole));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user", description = "Updates an existing user profile. Requires ADMIN role.")
    public ResponseEntity<UserResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest request) {
        logger.info("[UserController] PUT /api/users/{} - Updating user", id);
        UserResponse response = userService.update(id, request);
        logger.info("[UserController] User {} updated successfully", id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user", description = "Permanently deletes a user account. Requires ADMIN role.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        logger.info("[UserController] DELETE /api/users/{} - Deleting user", id);
        userService.deleteUser(id);
        logger.info("[UserController] User {} deleted successfully", id);
        return ResponseEntity.noContent().build();
    }
}
