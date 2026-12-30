package pl.durski.monitor.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.durski.monitor.dto.LiveEvent;
import reactor.core.publisher.BufferOverflowStrategy;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Service
public class LiveStreamService {

    private static final int BUFFER_SIZE = 256;

    private final Sinks.Many<LiveEvent> sink = Sinks.many().multicast().directBestEffort();

    @TransactionalEventListener(fallbackExecution = true)
    public synchronized void publish(LiveEvent event) {
        sink.tryEmitNext(event);
    }

    public Flux<LiveEvent> stream() {
        return sink.asFlux().onBackpressureBuffer(BUFFER_SIZE, BufferOverflowStrategy.DROP_OLDEST);
    }
}
