package pl.durski.monitor.dto;

import java.time.Instant;
import pl.durski.monitor.model.Machine;

public record MachineResponse(Long id, String name, String hostname, Instant lastSeenAt) {

    public static MachineResponse from(Machine machine) {
        return new MachineResponse(
                machine.getId(), machine.getName(), machine.getHostname(), machine.getLastSeenAt());
    }
}
