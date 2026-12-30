package pl.durski.monitor.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import pl.durski.monitor.model.ComparisonOperator;
import pl.durski.monitor.model.MetricType;

public record AlertRuleRequest(
        @NotNull Long machineId,
        @NotNull MetricType metricType,
        @NotNull ComparisonOperator operator,
        @NotNull @DecimalMin("0") @DecimalMax("100") Double threshold,
        @NotNull Boolean enabled) {
}
