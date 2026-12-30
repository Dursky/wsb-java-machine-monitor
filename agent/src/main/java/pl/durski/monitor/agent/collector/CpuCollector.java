package pl.durski.monitor.agent.collector;

import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import java.util.OptionalDouble;
import pl.durski.monitor.agent.model.MetricType;

public class CpuCollector implements MetricCollector {

    private final OperatingSystemMXBean system =
            ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);

    @Override
    public MetricType type() {
        return MetricType.CPU;
    }

    @Override
    public OptionalDouble collect() {
        double load = system.getCpuLoad();
        return load < 0 ? OptionalDouble.empty() : OptionalDouble.of(Percentages.clamp(load * 100));
    }
}
