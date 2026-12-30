package pl.durski.monitor.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.durski.monitor.model.Machine;

public interface MachineRepository extends JpaRepository<Machine, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    Optional<Machine> findByApiKeyHash(String apiKeyHash);
}
