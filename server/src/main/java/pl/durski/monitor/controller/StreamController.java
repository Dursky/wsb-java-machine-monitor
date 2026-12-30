package pl.durski.monitor.controller;

import java.time.Duration;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.durski.monitor.service.LiveStreamService;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/stream")
public class StreamController {

    private static final Duration HEARTBEAT = Duration.ofSeconds(15);

    private final LiveStreamService liveStreamService;

    public StreamController(LiveStreamService liveStreamService) {
        this.liveStreamService = liveStreamService;
    }

    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> stream(@AuthenticationPrincipal Jwt jwt) {
        Flux<ServerSentEvent<Object>> events = liveStreamService.stream()
                .map(event -> ServerSentEvent.builder(event.data()).event(event.type()).build());
        Flux<ServerSentEvent<Object>> heartbeat = Flux.interval(Duration.ZERO, HEARTBEAT)
                .map(tick -> ServerSentEvent.<Object>builder().comment("ping").build());
        return Flux.merge(events, heartbeat).take(Duration.between(Instant.now(), jwt.getExpiresAt()));
    }
}
