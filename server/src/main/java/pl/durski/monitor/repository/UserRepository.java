package pl.durski.monitor.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.durski.monitor.model.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
