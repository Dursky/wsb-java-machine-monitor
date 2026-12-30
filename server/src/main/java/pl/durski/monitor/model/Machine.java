package pl.durski.monitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "machine")
public class Machine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false)
    private String hostname;

    @Column(name = "api_key_hash", nullable = false, unique = true, length = 64)
    private String apiKeyHash;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    protected Machine() {
    }

    public Machine(String name, String hostname, String apiKeyHash) {
        this.name = name;
        this.hostname = hostname;
        this.apiKeyHash = apiKeyHash;
    }

    public void update(String name, String hostname) {
        this.name = name;
        this.hostname = hostname;
    }

    public void markSeen(Instant time) {
        this.lastSeenAt = time;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getHostname() {
        return hostname;
    }

    public String getApiKeyHash() {
        return apiKeyHash;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }
}
