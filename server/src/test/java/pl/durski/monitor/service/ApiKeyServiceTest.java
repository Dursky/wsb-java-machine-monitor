package pl.durski.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.repository.MachineRepository;

class ApiKeyServiceTest {

    private final MachineRepository machines = mock(MachineRepository.class);
    private final ApiKeyService apiKeyService = new ApiKeyService(machines);

    @Test
    void verifiesApiKeyByItsHash() {
        String apiKey = apiKeyService.generate();
        Machine machine = mock(Machine.class);
        when(machine.getId()).thenReturn(7L);
        when(machines.findByApiKeyHash(apiKeyService.hash(apiKey))).thenReturn(Optional.of(machine));

        assertThat(apiKeyService.findMachineId(apiKey)).contains(7L);
        assertThat(apiKeyService.findMachineId("wrong-key")).isEmpty();
        assertThat(apiKeyService.hash(apiKey)).hasSize(64).isNotEqualTo(apiKey);
    }
}
