package pl.durski.monitor.agent.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.durski.monitor.agent.model.MetricType;
import pl.durski.monitor.agent.model.Sample;

class ServerClientTest {

    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> apiKey = new AtomicReference<>();
    private HttpServer server;
    private int status = 201;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/measurements", exchange -> {
            apiKey.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsSamplesWithApiKey() throws Exception {
        client().send(List.of(new Sample(MetricType.CPU, 42.5), new Sample(MetricType.DISK, 70)));

        assertThat(apiKey.get()).isEqualTo("secret");
        assertThat(body.get()).isEqualTo(
                "{\"samples\":[{\"metricType\":\"CPU\",\"value\":42.5},{\"metricType\":\"DISK\",\"value\":70.0}]}");
    }

    @Test
    void failsWhenServerRejectsRequest() {
        status = 401;

        assertThatThrownBy(() -> client().send(List.of(new Sample(MetricType.CPU, 1))))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("401");
    }

    private ServerClient client() {
        return new ServerClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"), "secret");
    }
}
