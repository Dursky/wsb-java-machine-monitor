package pl.durski.monitor.config;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pl.durski.monitor.model.Role;
import pl.durski.monitor.model.User;
import pl.durski.monitor.repository.UserRepository;

@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AdminProperties properties;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AdminInitializer(AdminProperties properties, UserRepository users, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (isBlank(properties.email()) || isBlank(properties.password())) {
            log.info("Admin account is not configured");
            return;
        }
        if (properties.password().length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 8 characters long");
        }
        String email = properties.email().strip().toLowerCase(Locale.ROOT);
        users.findByEmail(email).ifPresentOrElse(this::verifyRole, () -> {
            users.save(new User(email, passwordEncoder.encode(properties.password()), Role.ADMIN));
            log.info("Admin account created");
        });
    }

    private void verifyRole(User user) {
        if (user.getRole() != Role.ADMIN) {
            log.warn("ADMIN_EMAIL belongs to user id={} without the ADMIN role", user.getId());
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
