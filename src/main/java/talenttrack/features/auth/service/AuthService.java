package talenttrack.features.auth.service;

import talenttrack.shared.config.JwtService;
import talenttrack.shared.dto.LoginRequest;
import talenttrack.shared.dto.LoginResponse;
import talenttrack.features.user.model.User;
import talenttrack.features.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public LoginResponse login(LoginRequest request) {
        logger.info("[AuthService] Login attempt for email: {}", request.getEmail());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
            logger.info("[AuthService] Authentication successful for: {}", request.getEmail());
        } catch (BadCredentialsException e) {
            logger.warn("[AuthService] Authentication failed for {}: Invalid credentials", request.getEmail());
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    logger.warn("[AuthService] User not found: {}", request.getEmail());
                    return new UsernameNotFoundException("User not found");
                });

        logger.debug("[AuthService] Generating JWT token for user: {}", request.getEmail());
        // Build UserDetails manually to include role
        org.springframework.security.core.userdetails.User userDetails =
                new org.springframework.security.core.userdetails.User(
                        user.getEmail(),
                        user.getPassword(),
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName()))
                );

        String token = jwtService.generateToken(userDetails);
        logger.info("[AuthService] JWT token generated successfully for: {}", request.getEmail());

        return LoginResponse.of(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName()
        );
    }
}
