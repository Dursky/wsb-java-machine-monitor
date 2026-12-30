package pl.durski.monitor.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AgentConfigTest {

    @Test
    void usesDefaults() {
        AgentConfig config = AgentConfig.from(Map.of("API_KEY", "key"));

        assertThat(config.serverUrl()).isEqualTo(URI.create("http://localhost:8080"));
        assertThat(config.interval()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    void requiresApiKey() {
        assertThatThrownBy(() -> AgentConfig.from(Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
