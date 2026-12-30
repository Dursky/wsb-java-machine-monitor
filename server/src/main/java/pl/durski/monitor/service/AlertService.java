package pl.durski.monitor.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.durski.monitor.dto.AlertResponse;
import pl.durski.monitor.dto.LiveEvent;
import pl.durski.monitor.exception.AlertAlreadyHandledException;
import pl.durski.monitor.exception.AlertNotFoundException;
import pl.durski.monitor.exception.InvalidAlertStatusException;
import pl.durski.monitor.model.Alert;
import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.AlertStatus;
import pl.durski.monitor.model.Measurement;
import pl.durski.monitor.repository.AlertRepository;
import pl.durski.monitor.repository.AlertRuleRepository;

@Service
@Transactional
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private static final Limit MAX_RESULTS = Limit.of(200);

    private final AlertRuleRepository rules;
    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;

    public AlertService(AlertRuleRepository rules, AlertRepository alerts, ApplicationEventPublisher events) {
        this.rules = rules;
        this.alerts = alerts;
        this.events = events;
    }

    public void evaluate(Long machineId, List<Measurement> measurements) {
        for (Measurement measurement : measurements) {
            rules.findByMachineIdAndMetricTypeAndEnabledTrue(machineId, measurement.getMetricType())
                    .forEach(rule -> apply(rule, measurement));
        }
    }

    public void resolveActive(AlertRule rule) {
        findActive(rule).ifPresent(alert -> resolve(alert, Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> findAll(AlertStatus status) {
        List<Alert> found = status == null
                ? alerts.findAllByOrderByOpenedAtDesc(MAX_RESULTS)
                : alerts.findByStatusOrderByOpenedAtDesc(status, MAX_RESULTS);
        return found.stream().map(AlertResponse::from).toList();
    }

    public AlertResponse changeStatus(Long id, AlertStatus status) {
        if (status != AlertStatus.ACKNOWLEDGED) {
            throw new InvalidAlertStatusException();
        }
        Alert alert = alerts.findForUpdate(id).orElseThrow(() -> new AlertNotFoundException(id));
        if (alert.getStatus() != AlertStatus.OPEN) {
            throw new AlertAlreadyHandledException();
        }
        alert.acknowledge(Instant.now());
        log.info("Acknowledged alert id={}", id);
        return publish(alert);
    }

    private void apply(AlertRule rule, Measurement measurement) {
        boolean breached = rule.isBreachedBy(measurement.getValue());
        Optional<Alert> active = findActive(rule);
        if (breached && active.isEmpty()) {
            Alert alert = alerts.save(new Alert(rule, measurement.getValue(), measurement.getRecordedAt()));
            log.info("Opened alert id={} for rule id={}", alert.getId(), rule.getId());
            publish(alert);
        } else if (!breached) {
            active.ifPresent(alert -> resolve(alert, measurement.getRecordedAt()));
        }
    }

    private Optional<Alert> findActive(AlertRule rule) {
        return alerts.findByRuleIdAndStatusNot(rule.getId(), AlertStatus.RESOLVED);
    }

    private void resolve(Alert alert, Instant time) {
        alert.resolve(time);
        log.info("Resolved alert id={}", alert.getId());
        publish(alert);
    }

    private AlertResponse publish(Alert alert) {
        AlertResponse response = AlertResponse.from(alert);
        events.publishEvent(new LiveEvent("alert", response));
        return response;
    }
}
