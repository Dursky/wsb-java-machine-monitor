package pl.durski.monitor.agent.collector;

import java.util.OptionalDouble;
import pl.durski.monitor.agent.model.MetricType;

public interface MetricCollector {

    MetricType type();

    OptionalDouble collect();
}
