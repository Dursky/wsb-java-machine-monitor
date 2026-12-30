package pl.durski.monitor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MachineRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 255) String hostname) {
}
