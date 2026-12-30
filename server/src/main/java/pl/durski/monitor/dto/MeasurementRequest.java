package pl.durski.monitor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import pl.durski.monitor.model.MetricType;

public record MeasurementRequest(@NotEmpty @Size(max = 10) List<@NotNull @Valid Sample> samples) {

    public record Sample(
            @NotNull MetricType metricType,
            @NotNull @DecimalMin("0") @DecimalMax("100") Double value) {
    }
}
