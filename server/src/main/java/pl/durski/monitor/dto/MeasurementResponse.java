package pl.durski.monitor.dto;

import java.time.Instant;
import pl.durski.monitor.model.Measurement;
import pl.durski.monitor.model.MetricType;

public record MeasurementResponse(Long id, MetricType metricType, double value, Instant recordedAt) {

    public static MeasurementResponse from(Measurement measurement) {
        return new MeasurementResponse(
                measurement.getId(),
                measurement.getMetricType(),
                measurement.getValue(),
                measurement.getRecordedAt());
    }
}
