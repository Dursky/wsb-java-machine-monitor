package pl.durski.monitor.agent.collector;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MemoryCollectorTest {

    @TempDir
    Path directory;

    @Test
    void calculatesUsageFromAvailableMemory() throws IOException {
        Path memoryInfo = Files.writeString(directory.resolve("meminfo"), """
                MemTotal:       1000 kB
                MemFree:         100 kB
                MemAvailable:    250 kB
                """);

        assertThat(new MemoryCollector(memoryInfo).collect()).hasValue(75.0);
    }
}
