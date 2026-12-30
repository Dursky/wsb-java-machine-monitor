package pl.durski.monitor.dto;

import java.time.Instant;
import pl.durski.monitor.model.Alert;
import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.AlertStatus;
import pl.durski.monitor.model.ComparisonOperator;
import pl.durski.monitor.model.MetricType;

public record AlertResponse(
        Long id,
        Long ruleId,
        Long machineId,
        String machineName,
        MetricType metricType,
        ComparisonOperator operator,
        double threshold,
        AlertStatus status,
        double value,
        Instant openedAt,
        Instant acknowledgedAt,
        Instant resolvedAt) {

    public static AlertResponse from(Alert alert) {
        AlertRule rule = alert.getRule();
        return new AlertResponse(
                alert.getId(),
                rule.getId(),
                rule.getMachine().getId(),
                rule.getMachine().getName(),
                rule.getMetricType(),
                rule.getOperator(),
                rule.getThreshold(),
                alert.getStatus(),
                alert.getValue(),
                alert.getOpenedAt(),
                alert.getAcknowledgedAt(),
                alert.getResolvedAt());
    }
}
