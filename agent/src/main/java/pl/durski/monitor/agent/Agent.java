package pl.durski.monitor.agent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import pl.durski.monitor.agent.client.ServerClient;
import pl.durski.monitor.agent.collector.MetricCollector;
import pl.durski.monitor.agent.model.Sample;

public class Agent {

    private final List<MetricCollector> collectors;
    private final ServerClient client;

    public Agent(List<MetricCollector> collectors, ServerClient client) {
        this.collectors = List.copyOf(collectors);
        this.client = client;
    }

    public void report() throws IOException, InterruptedException {
        List<Sample> samples = new ArrayList<>();
        for (MetricCollector collector : collectors) {
            collector.collect()
                    .ifPresent(value -> samples.add(new Sample(collector.type(), value)));
        }
        if (!samples.isEmpty()) {
            client.send(samples);
        }
    }
}
