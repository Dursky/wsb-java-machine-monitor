package pl.durski.monitor.agent.collector;

import java.util.OptionalDouble;

final class Percentages {

    private Percentages() {
    }

    static OptionalDouble used(long total, long available) {
        if (total <= 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(clamp(100.0 * (total - available) / total));
    }

    static double clamp(double value) {
        return Math.max(0, Math.min(100, value));
    }
}
