package pl.durski.monitor.dto;

import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.ComparisonOperator;
import pl.durski.monitor.model.MetricType;

public record AlertRuleResponse(
        Long id,
        Long machineId,
        MetricType metricType,
        ComparisonOperator operator,
        double threshold,
        boolean enabled) {

    public static AlertRuleResponse from(AlertRule rule) {
        return new AlertRuleResponse(
                rule.getId(),
                rule.getMachine().getId(),
                rule.getMetricType(),
                rule.getOperator(),
                rule.getThreshold(),
                rule.isEnabled());
    }
}
