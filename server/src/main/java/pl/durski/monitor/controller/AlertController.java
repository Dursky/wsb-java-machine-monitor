package pl.durski.monitor.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.durski.monitor.dto.AlertResponse;
import pl.durski.monitor.dto.AlertUpdateRequest;
import pl.durski.monitor.model.AlertStatus;
import pl.durski.monitor.service.AlertService;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<AlertResponse> findAll(@RequestParam(required = false) AlertStatus status) {
        return alertService.findAll(status);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse changeStatus(@PathVariable Long id, @Valid @RequestBody AlertUpdateRequest request) {
        return alertService.changeStatus(id, request.status());
    }
}
