package pl.durski.monitor.dto;

import java.util.List;

public record MachineMeasurements(Long machineId, List<MeasurementResponse> measurements) {
}
