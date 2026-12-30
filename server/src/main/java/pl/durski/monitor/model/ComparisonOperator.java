package pl.durski.monitor.model;

public enum ComparisonOperator {
    GREATER_THAN,
    LESS_THAN;

    public boolean matches(double value, double threshold) {
        return this == GREATER_THAN ? value > threshold : value < threshold;
    }
}
