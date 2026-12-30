package pl.durski.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.durski.monitor.dto.LiveEvent;
import reactor.core.Disposable;

class LiveStreamServiceTest {

    private final LiveStreamService liveStreamService = new LiveStreamService();

    @Test
    void deliversPublishedEventsToSubscribers() {
        List<LiveEvent> received = new ArrayList<>();
        Disposable subscription = liveStreamService.stream().subscribe(received::add);
        LiveEvent event = new LiveEvent("measurement", 42);

        liveStreamService.publish(event);

        subscription.dispose();
        assertThat(received).containsExactly(event);
    }
}
