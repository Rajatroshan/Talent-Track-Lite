package talenttrack.features.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import talenttrack.features.auth.service.AuthService;
import talenttrack.features.user.service.UserService;
import talenttrack.shared.dto.LoginRequest;
import talenttrack.shared.dto.LoginResponse;
import talenttrack.shared.dto.RegisterRequest;
import talenttrack.shared.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register and login to obtain JWT tokens")
public class AuthController {
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private final UserService userService;
    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Creates a new user account with the specified role (ADMIN, RECRUITER, or INTERVIEWER)")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        logger.info("[AuthController] POST /api/auth/register - New registration attempt for: {}", request.getEmail());
        UserResponse response = userService.register(request);
        logger.info("[AuthController] User registered successfully - ID: {}, Role: {}", response.getId(), response.getRole());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticates with email and password, returns a JWT token")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        logger.info("[AuthController] POST /api/auth/login - Authentication attempt for: {}", request.getEmail());
        LoginResponse response = authService.login(request);
        logger.info("[AuthController] User authenticated and token generated for: {}", request.getEmail());
        return ResponseEntity.ok(response);
    }
}
