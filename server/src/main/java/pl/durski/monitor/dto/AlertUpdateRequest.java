package pl.durski.monitor.dto;

import jakarta.validation.constraints.NotNull;
import pl.durski.monitor.model.AlertStatus;

public record AlertUpdateRequest(@NotNull AlertStatus status) {
}
