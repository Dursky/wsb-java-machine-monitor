package pl.durski.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import pl.durski.monitor.model.Alert;
import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.AlertStatus;
import pl.durski.monitor.model.ComparisonOperator;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.model.Measurement;
import pl.durski.monitor.model.MetricType;
import pl.durski.monitor.repository.AlertRepository;
import pl.durski.monitor.repository.AlertRuleRepository;

class AlertServiceTest {

    private final AlertRuleRepository rules = mock(AlertRuleRepository.class);
    private final AlertRepository alerts = mock(AlertRepository.class);
    private final AlertService alertService = new AlertService(rules, alerts, mock(ApplicationEventPublisher.class));
    private final Machine machine = new Machine("server-1", "host", "hash");
    private final AlertRule rule =
            new AlertRule(machine, MetricType.CPU, ComparisonOperator.GREATER_THAN, 80, true);

    @BeforeEach
    void setUp() {
        when(rules.findByMachineIdAndMetricTypeAndEnabledTrue(1L, MetricType.CPU)).thenReturn(List.of(rule));
        when(alerts.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void opensAlertWhenThresholdIsExceeded() {
        when(alerts.findByRuleIdAndStatusNot(any(), any())).thenReturn(Optional.empty());

        alertService.evaluate(1L, List.of(measurement(95)));

        verify(alerts).save(any(Alert.class));
    }

    @Test
    void resolvesAlertWhenValueReturnsToNormal() {
        Alert alert = new Alert(rule, 95, Instant.now());
        when(alerts.findByRuleIdAndStatusNot(any(), any())).thenReturn(Optional.of(alert));

        alertService.evaluate(1L, List.of(measurement(40)));

        assertThat(alert.getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(alert.getResolvedAt()).isNotNull();
    }

    @Test
    void doesNotOpenSecondAlertForSameRule() {
        when(alerts.findByRuleIdAndStatusNot(any(), any()))
                .thenReturn(Optional.of(new Alert(rule, 95, Instant.now())));

        alertService.evaluate(1L, List.of(measurement(97)));

        verify(alerts, never()).save(any(Alert.class));
    }

    private Measurement measurement(double value) {
        return new Measurement(machine, MetricType.CPU, value, Instant.now());
    }
}
