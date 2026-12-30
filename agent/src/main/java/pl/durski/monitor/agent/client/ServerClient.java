package pl.durski.monitor.agent.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import pl.durski.monitor.agent.model.Sample;

public class ServerClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(TIMEOUT)
            .build();
    private final URI endpoint;
    private final String apiKey;

    public ServerClient(URI serverUrl, String apiKey) {
        this.endpoint = URI.create(serverUrl.toString().replaceAll("/+$", "") + "/api/v1/measurements");
        this.apiKey = apiKey;
    }

    public void send(List<Sample> samples) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("X-Api-Key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(toJson(samples)))
                .build();
        HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != 201) {
            throw new IOException("Server responded with status " + response.statusCode());
        }
    }

    private String toJson(List<Sample> samples) {
        return samples.stream()
                .map(sample -> "{\"metricType\":\"" + sample.metricType() + "\",\"value\":" + sample.value() + "}")
                .collect(Collectors.joining(",", "{\"samples\":[", "]}"));
    }
}
