package pl.durski.monitor.agent.collector;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalDouble;
import pl.durski.monitor.agent.model.MetricType;

public class DiskCollector implements MetricCollector {

    private final Path path;

    public DiskCollector(Path path) {
        this.path = path;
    }

    @Override
    public MetricType type() {
        return MetricType.DISK;
    }

    @Override
    public OptionalDouble collect() {
        try {
            FileStore store = Files.getFileStore(path);
            return Percentages.used(store.getTotalSpace(), store.getUsableSpace());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
