package pl.durski.monitor.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.durski.monitor.dto.LiveEvent;
import pl.durski.monitor.dto.MachineMeasurements;
import pl.durski.monitor.dto.MeasurementRequest;
import pl.durski.monitor.dto.MeasurementResponse;
import pl.durski.monitor.exception.InvalidTimeRangeException;
import pl.durski.monitor.exception.MachineNotFoundException;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.model.Measurement;
import pl.durski.monitor.model.MetricType;
import pl.durski.monitor.repository.MachineRepository;
import pl.durski.monitor.repository.MeasurementRepository;

@Service
public class MeasurementService {

    private static final Duration DEFAULT_RANGE = Duration.ofHours(24);
    private static final Limit MAX_RESULTS = Limit.of(1000);

    private final MachineRepository machines;
    private final MeasurementRepository measurements;

    private final AlertService alertService;
    private final ApplicationEventPublisher events;

    public MeasurementService(
            MachineRepository machines,
            MeasurementRepository measurements,
            AlertService alertService,
            ApplicationEventPublisher events) {
        this.machines = machines;
        this.measurements = measurements;
        this.alertService = alertService;
        this.events = events;
    }

    @Transactional
    public List<MeasurementResponse> record(Long machineId, MeasurementRequest request) {
        Machine machine = machines.findForUpdate(machineId)
                .orElseThrow(() -> new MachineNotFoundException(machineId));
        Instant now = Instant.now();
        machine.markSeen(now);
        List<Measurement> saved = measurements.saveAll(request.samples().stream()
                .map(sample -> new Measurement(machine, sample.metricType(), sample.value(), now))
                .toList());
        alertService.evaluate(machineId, saved);
        List<MeasurementResponse> responses = saved.stream().map(MeasurementResponse::from).toList();
        events.publishEvent(new LiveEvent("measurement", new MachineMeasurements(machineId, responses)));
        return responses;
    }

    @Transactional(readOnly = true)
    public List<MeasurementResponse> history(Long machineId, MetricType metricType, Instant from, Instant to) {
        if (!machines.existsById(machineId)) {
            throw new MachineNotFoundException(machineId);
        }
        Instant end = to != null ? to : Instant.now();
        Instant start = from != null ? from : end.minus(DEFAULT_RANGE);
        if (start.isAfter(end)) {
            throw new InvalidTimeRangeException();
        }
        return measurements
                .findByMachineIdAndMetricTypeAndRecordedAtBetweenOrderByRecordedAtDesc(
                        machineId, metricType, start, end, MAX_RESULTS)
                .reversed()
                .stream()
                .map(MeasurementResponse::from)
                .toList();
    }
}
