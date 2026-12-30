package pl.durski.monitor.agent.collector;

import com.sun.management.OperatingSystemMXBean;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import pl.durski.monitor.agent.model.MetricType;

public class MemoryCollector implements MetricCollector {

    private final Path memoryInfo;

    public MemoryCollector() {
        this(Path.of("/proc/meminfo"));
    }

    MemoryCollector(Path memoryInfo) {
        this.memoryInfo = memoryInfo;
    }

    @Override
    public MetricType type() {
        return MetricType.MEMORY;
    }

    @Override
    public OptionalDouble collect() {
        return Files.isReadable(memoryInfo) ? fromMemoryInfo() : fromSystem();
    }

    private OptionalDouble fromMemoryInfo() {
        try {
            List<String> lines = Files.readAllLines(memoryInfo);
            OptionalLong total = read(lines, "MemTotal:");
            OptionalLong available = read(lines, "MemAvailable:");
            if (total.isEmpty() || available.isEmpty()) {
                return fromSystem();
            }
            return Percentages.used(total.getAsLong(), available.getAsLong());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private OptionalDouble fromSystem() {
        OperatingSystemMXBean system = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
        return Percentages.used(system.getTotalMemorySize(), system.getFreeMemorySize());
    }

    private OptionalLong read(List<String> lines, String key) {
        return lines.stream()
                .filter(line -> line.startsWith(key))
                .map(line -> line.substring(key.length()).strip().split("\\s+")[0])
                .mapToLong(Long::parseLong)
                .findFirst();
    }
}
