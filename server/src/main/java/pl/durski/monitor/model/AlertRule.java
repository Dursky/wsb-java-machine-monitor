package pl.durski.monitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "alert_rule")
public class AlertRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false, length = 20)
    private MetricType metricType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComparisonOperator operator;

    @Column(nullable = false)
    private double threshold;

    @Column(nullable = false)
    private boolean enabled;

    protected AlertRule() {
    }

    public AlertRule(
            Machine machine, MetricType metricType, ComparisonOperator operator, double threshold, boolean enabled) {
        this.machine = machine;
        this.metricType = metricType;
        this.operator = operator;
        this.threshold = threshold;
        this.enabled = enabled;
    }

    public boolean update(
            Machine machine, MetricType metricType, ComparisonOperator operator, double threshold, boolean enabled) {
        boolean changed = !Objects.equals(this.machine.getId(), machine.getId())
                || this.metricType != metricType
                || this.operator != operator
                || this.threshold != threshold
                || this.enabled != enabled;
        this.machine = machine;
        this.metricType = metricType;
        this.operator = operator;
        this.threshold = threshold;
        this.enabled = enabled;
        return changed;
    }

    public boolean isBreachedBy(double value) {
        return operator.matches(value, threshold);
    }

    public Long getId() {
        return id;
    }

    public Machine getMachine() {
        return machine;
    }

    public MetricType getMetricType() {
        return metricType;
    }

    public ComparisonOperator getOperator() {
        return operator;
    }

    public double getThreshold() {
        return threshold;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
