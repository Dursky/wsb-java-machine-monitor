package pl.durski.monitor.service;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.durski.monitor.dto.LoginRequest;
import pl.durski.monitor.dto.RegisterRequest;
import pl.durski.monitor.dto.TokenResponse;
import pl.durski.monitor.dto.UserResponse;
import pl.durski.monitor.exception.EmailAlreadyUsedException;
import pl.durski.monitor.exception.InvalidCredentialsException;
import pl.durski.monitor.model.Role;
import pl.durski.monitor.model.User;
import pl.durski.monitor.repository.UserRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = users.save(new User(email, passwordEncoder.encode(request.password()), Role.VIEWER));
        log.info("Registered user id={}", user.getId());
        return UserResponse.from(user);
    }

    public TokenResponse login(LoginRequest request) {
        User user = users.findByEmail(normalize(request.email()))
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> {
                    log.warn("Failed login attempt");
                    return new InvalidCredentialsException();
                });
        log.info("User id={} logged in", user.getId());
        return tokenService.issue(user);
    }

    private String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
