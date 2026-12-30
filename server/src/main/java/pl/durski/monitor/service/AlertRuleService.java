package pl.durski.monitor.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.durski.monitor.dto.AlertRuleRequest;
import pl.durski.monitor.dto.AlertRuleResponse;
import pl.durski.monitor.exception.AlertRuleNotFoundException;
import pl.durski.monitor.exception.MachineNotFoundException;
import pl.durski.monitor.model.AlertRule;
import pl.durski.monitor.model.Machine;
import pl.durski.monitor.repository.AlertRuleRepository;
import pl.durski.monitor.repository.MachineRepository;

@Service
@Transactional
public class AlertRuleService {

    private static final Logger log = LoggerFactory.getLogger(AlertRuleService.class);

    private final AlertRuleRepository rules;
    private final MachineRepository machines;
    private final AlertService alertService;

    public AlertRuleService(AlertRuleRepository rules, MachineRepository machines, AlertService alertService) {
        this.rules = rules;
        this.machines = machines;
        this.alertService = alertService;
    }

    @Transactional(readOnly = true)
    public List<AlertRuleResponse> findAll() {
        return rules.findAll(Sort.by("id")).stream().map(AlertRuleResponse::from).toList();
    }

    public AlertRuleResponse create(AlertRuleRequest request) {
        AlertRule rule = rules.save(new AlertRule(
                getMachine(request.machineId()),
                request.metricType(),
                request.operator(),
                request.threshold(),
                request.enabled()));
        log.info("Created alert rule id={}", rule.getId());
        return AlertRuleResponse.from(rule);
    }

    public AlertRuleResponse update(Long id, AlertRuleRequest request) {
        AlertRule rule = get(id);
        boolean changed = rule.update(
                getMachine(request.machineId()),
                request.metricType(),
                request.operator(),
                request.threshold(),
                request.enabled());
        if (changed) {
            alertService.resolveActive(rule);
        }
        return AlertRuleResponse.from(rule);
    }

    public void delete(Long id) {
        rules.delete(get(id));
        log.info("Deleted alert rule id={}", id);
    }

    private AlertRule get(Long id) {
        return rules.findById(id).orElseThrow(() -> new AlertRuleNotFoundException(id));
    }

    private Machine getMachine(Long id) {
        return machines.findById(id).orElseThrow(() -> new MachineNotFoundException(id));
    }
}
