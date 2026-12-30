package pl.durski.monitor.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import pl.durski.monitor.dto.MachineRequest;
import pl.durski.monitor.exception.MachineNameUsedException;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.repository.MachineRepository;

class MachineServiceTest {

    private final MachineRepository machines = mock(MachineRepository.class);
    private final MachineService machineService = new MachineService(machines, new ApiKeyService(machines));

    @Test
    void createRejectsUsedName() {
        when(machines.existsByName("server-1")).thenReturn(true);

        assertThatThrownBy(() -> machineService.create(new MachineRequest("server-1", "host")))
                .isInstanceOf(MachineNameUsedException.class);
        verify(machines, never()).save(any(Machine.class));
    }
}
