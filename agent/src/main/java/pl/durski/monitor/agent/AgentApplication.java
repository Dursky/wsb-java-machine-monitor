package pl.durski.monitor.agent;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import pl.durski.monitor.agent.client.ServerClient;
import pl.durski.monitor.agent.collector.CpuCollector;
import pl.durski.monitor.agent.collector.DiskCollector;
import pl.durski.monitor.agent.collector.MemoryCollector;

public final class AgentApplication {

    private static final System.Logger LOG = System.getLogger(AgentApplication.class.getName());

    private AgentApplication() {
    }

    public static void main(String[] args) {
        AgentConfig config = AgentConfig.from(System.getenv());
        Agent agent = new Agent(
                List.of(new CpuCollector(), new MemoryCollector(), new DiskCollector(config.diskPath())),
                new ServerClient(config.serverUrl(), config.apiKey()));
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(
                () -> report(agent), 0, config.interval().toSeconds(), TimeUnit.SECONDS);
        LOG.log(Level.INFO, "Agent started, reporting to " + config.serverUrl());
    }

    private static void report(Agent agent) {
        try {
            agent.report();
        } catch (IOException | RuntimeException exception) {
            LOG.log(Level.WARNING, "Report failed: " + exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
