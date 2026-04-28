package talenttrack.features.user.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import talenttrack.features.auth.model.AppRole;
import talenttrack.features.auth.repository.AppRoleRepository;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import talenttrack.features.user.repository.UserSpecification;
import talenttrack.shared.dto.PagedResponse;
import talenttrack.shared.dto.RegisterRequest;
import talenttrack.shared.dto.UserResponse;
import talenttrack.shared.exception.DuplicateResourceException;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.shared.notification.UserRegistrationNotificationService;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;
    private final AppRoleRepository appRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserRegistrationNotificationService userRegistrationNotificationService;

    public UserResponse register(RegisterRequest request) {
        logger.info("[UserService] Registering new user with email: {}", request.getEmail());
        if (userRepository.existsByEmail(request.getEmail())) {
            logger.warn("[UserService] Registration failed - Email already registered: {}", request.getEmail());
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        AppRole role = appRoleRepository.findByName(request.getRole())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", request.getRole()));

        // Store plain password before encoding
        String plainPassword = request.getPassword();

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(plainPassword))
                .role(role)
                .build();

        User savedUser = userRepository.save(user);
        logger.info("[UserService] User registered successfully - ID: {}, Email: {}, Role: {}", savedUser.getId(), savedUser.getEmail(), savedUser.getRole().getName());

        // Send registration email
        try {
            userRegistrationNotificationService.sendRegistrationEmail(savedUser, plainPassword);
        } catch (Exception e) {
            logger.error("[UserService] Failed to send registration email for user: {} - {}", savedUser.getEmail(), e.getMessage());
            // Don't fail the registration if email sending fails, just log the error
        }

        return UserResponse.fromEntity(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        logger.debug("[UserService] Fetching user by ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    logger.warn("[UserService] User not found with ID: {}", id);
                    return new ResourceNotFoundException("User", "id", id);
                });
        logger.debug("[UserService] User found - Email: {}", user.getEmail());
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getByEmail(String email) {
        logger.debug("[UserService] Fetching user by email: {}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    logger.warn("[UserService] User not found with email: {}", email);
                    return new ResourceNotFoundException("User", "email", email);
                });
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllByRole(AppRole role) {
        return userRepository.findByRole(role).stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    /**
     * Paginated + filtered user listing.
     * All filter params are optional — pass null to skip a filter.
     */
    @Transactional(readOnly = true)
    public PagedResponse<UserResponse> getAllPagedFiltered(String name, String email, String role, Boolean active, Pageable pageable) {
        Specification<User> spec = Specification
                .where(UserSpecification.hasName(name))
                .and(UserSpecification.hasEmail(email))
                .and(UserSpecification.hasRole(role))
                .and(UserSpecification.isActive(active));

        Page<User> page = userRepository.findAll(spec, pageable);
        return PagedResponse.from(page, UserResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByRole(AppRole role) {
        return userRepository.findByRole(role).stream()
                .filter(User::isActive)
                .map(UserResponse::fromEntity)
                .toList();
    }

    public UserResponse createUser(talenttrack.shared.dto.UserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User with email " + request.getEmail() + " already exists");
        }

        AppRole role = appRoleRepository.findByName(request.getRole())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", request.getRole()));

        String plainPassword = request.getPassword();

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(plainPassword))
                .role(role)
                .active(true)
                .build();

        User savedUser = userRepository.save(user);

        // Send registration email
        try {
            if ("ADMIN".equals(role.getName())) {
                userRegistrationNotificationService.sendAdminWelcomeEmail(savedUser, plainPassword);
            } else {
                userRegistrationNotificationService.sendRegistrationEmail(savedUser, plainPassword);
            }
        } catch (Exception e) {
            logger.error("[UserService] Failed to send registration email for user: {} - {}", savedUser.getEmail(), e.getMessage());
            // Don't fail the user creation if email sending fails
        }

        return UserResponse.fromEntity(savedUser);
    }

    public UserResponse update(Long userId, talenttrack.shared.dto.UserRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        String plainPassword = null;
        boolean passwordChanged = false;
        
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            plainPassword = request.getPassword();
            user.setPassword(passwordEncoder.encode(plainPassword));
            passwordChanged = true;
        }

        AppRole role = appRoleRepository.findByName(request.getRole())
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", request.getRole()));
        user.setRole(role);

        User updatedUser = userRepository.save(user);
        
        // Send update notification email if password was changed
        if (passwordChanged && plainPassword != null) {
            try {
                logger.info("[UserService] Sending update email for user: {}", updatedUser.getEmail());
                if ("ADMIN".equals(updatedUser.getRole().getName())) {
                    userRegistrationNotificationService.sendAdminWelcomeEmail(updatedUser, plainPassword);
                } else {
                    userRegistrationNotificationService.sendRegistrationEmail(updatedUser, plainPassword);
                }
            } catch (Exception e) {
                logger.error("[UserService] Failed to send update email for user: {} - {}", updatedUser.getEmail(), e.getMessage());
                // Don't fail the user update if email sending fails
            }
        }

        return UserResponse.fromEntity(updatedUser);
    }

    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if ("ADMIN".equals(user.getRole().getName()) && user.isActive()) {
            long activeAdmins = userRepository.findAll().stream()
                   .filter(u -> "ADMIN".equals(u.getRole().getName()) && u.isActive()).count();
            if (activeAdmins <= 1) {
                throw new IllegalStateException("Cannot deactivate the last active Admin.");
            }
        }
        
        user.setActive(!user.isActive());
        userRepository.save(user);
    }

    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Prevent deleting the last admin
        if ("ADMIN".equals(user.getRole().getName())) {
            long adminCount = userRepository.findAll().stream()
                    .filter(u -> "ADMIN".equals(u.getRole().getName())).count();
            if (adminCount <= 1) {
                throw new IllegalStateException("Cannot delete the last Admin user.");
            }
        }

        // Deactivate instead of hard delete to preserve data integrity
        user.setActive(false);
        userRepository.save(user);
    }
}
