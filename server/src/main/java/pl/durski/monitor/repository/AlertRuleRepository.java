package pl.durski.monitor.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.MetricType;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {

    List<AlertRule> findByMachineIdAndMetricTypeAndEnabledTrue(Long machineId, MetricType metricType);
}
