package pl.durski.monitor.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.stereotype.Service;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.repository.MachineRepository;

@Service
public class ApiKeyService {

    private static final int KEY_BYTES = 32;

    private final MachineRepository machines;
    private final SecureRandom random = new SecureRandom();

    public ApiKeyService(MachineRepository machines) {
        this.machines = machines;
    }

    public String generate() {
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String apiKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(apiKey.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public Optional<Long> findMachineId(String apiKey) {
        return machines.findByApiKeyHash(hash(apiKey)).map(Machine::getId);
    }
}
