package pl.durski.monitor.agent;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

public record AgentConfig(URI serverUrl, String apiKey, Duration interval, Path diskPath) {

    public static AgentConfig from(Map<String, String> environment) {
        String apiKey = value(environment, "API_KEY", "");
        if (apiKey.isEmpty()) {
            throw new IllegalArgumentException("API_KEY is required");
        }
        URI serverUrl = URI.create(value(environment, "SERVER_URL", "http://localhost:8080"));
        if (!"http".equals(serverUrl.getScheme()) && !"https".equals(serverUrl.getScheme())) {
            throw new IllegalArgumentException("SERVER_URL must start with http:// or https://");
        }
        long seconds = Long.parseLong(value(environment, "INTERVAL_SECONDS", "5"));
        if (seconds < 1) {
            throw new IllegalArgumentException("INTERVAL_SECONDS must be at least 1");
        }
        Path diskPath = Path.of(value(environment, "DISK_PATH", "/"));
        return new AgentConfig(serverUrl, apiKey, Duration.ofSeconds(seconds), diskPath);
    }

    private static String value(Map<String, String> environment, String name, String fallback) {
        String value = environment.getOrDefault(name, "").strip();
        return value.isEmpty() ? fallback : value;
    }
}
