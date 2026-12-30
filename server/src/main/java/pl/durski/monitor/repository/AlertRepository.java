package pl.durski.monitor.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import pl.durski.monitor.model.Alert;
import pl.durski.monitor.model.AlertStatus;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Alert> findByRuleIdAndStatusNot(Long ruleId, AlertStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Alert a where a.id = :id")
    Optional<Alert> findForUpdate(Long id);

    @EntityGraph(attributePaths = {"rule", "rule.machine"})
    List<Alert> findAllByOrderByOpenedAtDesc(Limit limit);

    @EntityGraph(attributePaths = {"rule", "rule.machine"})
    List<Alert> findByStatusOrderByOpenedAtDesc(AlertStatus status, Limit limit);
}
