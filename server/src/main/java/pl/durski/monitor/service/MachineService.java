package pl.durski.monitor.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.durski.monitor.dto.CreatedMachineResponse;
import pl.durski.monitor.dto.MachineRequest;
import pl.durski.monitor.dto.MachineResponse;
import pl.durski.monitor.exception.MachineNameUsedException;
import pl.durski.monitor.exception.MachineNotFoundException;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.repository.MachineRepository;

@Service
@Transactional
public class MachineService {

    private static final Logger log = LoggerFactory.getLogger(MachineService.class);

    private final MachineRepository machines;
    private final ApiKeyService apiKeyService;

    public MachineService(MachineRepository machines, ApiKeyService apiKeyService) {
        this.machines = machines;
        this.apiKeyService = apiKeyService;
    }

    @Transactional(readOnly = true)
    public List<MachineResponse> findAll() {
        return machines.findAll(Sort.by("name")).stream().map(MachineResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MachineResponse findById(Long id) {
        return MachineResponse.from(get(id));
    }

    public CreatedMachineResponse create(MachineRequest request) {
        String name = request.name().strip();
        if (machines.existsByName(name)) {
            throw new MachineNameUsedException();
        }
        String apiKey = apiKeyService.generate();
        Machine machine = machines.save(
                new Machine(name, request.hostname().strip(), apiKeyService.hash(apiKey)));
        log.info("Created machine id={}", machine.getId());
        return new CreatedMachineResponse(MachineResponse.from(machine), apiKey);
    }

    public MachineResponse update(Long id, MachineRequest request) {
        Machine machine = get(id);
        String name = request.name().strip();
        if (machines.existsByNameAndIdNot(name, id)) {
            throw new MachineNameUsedException();
        }
        machine.update(name, request.hostname().strip());
        return MachineResponse.from(machine);
    }

    public void delete(Long id) {
        machines.delete(get(id));
        log.info("Deleted machine id={}", id);
    }

    private Machine get(Long id) {
        return machines.findById(id).orElseThrow(() -> new MachineNotFoundException(id));
    }
}
