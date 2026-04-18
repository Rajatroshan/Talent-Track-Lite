package talenttrack.features.user.service;

import talenttrack.shared.dto.RegisterRequest;
import talenttrack.shared.dto.UserResponse;
import talenttrack.shared.exception.DuplicateResourceException;
import talenttrack.shared.exception.ResourceNotFoundException;
import talenttrack.features.user.model.User;
import talenttrack.shared.model.enums.Role;
import talenttrack.features.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserResponse register(RegisterRequest request) {
        logger.info("[UserService] Registering new user with email: {}", request.getEmail());
        if (userRepository.existsByEmail(request.getEmail())) {
            logger.warn("[UserService] Registration failed - Email already registered: {}", request.getEmail());
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .build();

        User savedUser = userRepository.save(user);
        logger.info("[UserService] User registered successfully - ID: {}, Email: {}, Role: {}", savedUser.getId(), savedUser.getEmail(), savedUser.getRole());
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
    public List<UserResponse> getAllByRole(Role role) {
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


    @Transactional(readOnly = true)
    public List<UserResponse> getUsersByRole(Role role) {
        return userRepository.findByRole(role).stream()
                .filter(User::isActive)
                .map(UserResponse::fromEntity)
                .toList();
    }

    public UserResponse createUser(talenttrack.shared.dto.UserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User with email " + request.getEmail() + " already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .active(true)
                .build();

        return UserResponse.fromEntity(userRepository.save(user));
    }

    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (user.getRole() == Role.ADMIN && user.isActive()) {
            long activeAdmins = userRepository.findByRole(Role.ADMIN).stream()
                   .filter(User::isActive).count();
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
        if (user.getRole() == Role.ADMIN) {
            long adminCount = userRepository.findByRole(Role.ADMIN).size();
            if (adminCount <= 1) {
                throw new IllegalStateException("Cannot delete the last Admin user.");
            }
        }

        // Deactivate instead of hard delete to preserve data integrity
        user.setActive(false);
        userRepository.save(user);
    }
}
