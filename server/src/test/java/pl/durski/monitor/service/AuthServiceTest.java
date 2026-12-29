package pl.durski.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.durski.monitor.dto.LoginRequest;
import pl.durski.monitor.dto.RegisterRequest;
import pl.durski.monitor.exception.EmailAlreadyUsedException;
import pl.durski.monitor.exception.InvalidCredentialsException;
import pl.durski.monitor.model.Role;
import pl.durski.monitor.model.User;
import pl.durski.monitor.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private TokenService tokenService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(users, passwordEncoder, tokenService);
    }

    @Test
    void registerStoresViewerWithHashedPassword() {
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(new RegisterRequest("Jan@Example.com", "secret-password"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("jan@example.com");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.VIEWER);
        assertThat(passwordEncoder.matches("secret-password", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsUsedEmail() {
        when(users.existsByEmail("jan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("jan@example.com", "secret-password")))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(users, never()).save(any(User.class));
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User("jan@example.com", passwordEncoder.encode("secret-password"), Role.VIEWER);
        when(users.findByEmail("jan@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("jan@example.com", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(tokenService, never()).issue(any(User.class));
    }
}
