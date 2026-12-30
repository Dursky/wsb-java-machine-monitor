package pl.durski.monitor.repository;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.durski.monitor.model.Measurement;
import pl.durski.monitor.model.MetricType;

public interface MeasurementRepository extends JpaRepository<Measurement, Long> {

    List<Measurement> findByMachineIdAndMetricTypeAndRecordedAtBetweenOrderByRecordedAtDesc(
            Long machineId, MetricType metricType, Instant from, Instant to, Limit limit);
}
