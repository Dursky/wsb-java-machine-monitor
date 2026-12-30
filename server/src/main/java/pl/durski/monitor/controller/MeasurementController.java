package pl.durski.monitor.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.durski.monitor.dto.MeasurementRequest;
import pl.durski.monitor.dto.MeasurementResponse;
import pl.durski.monitor.model.MetricType;
import pl.durski.monitor.service.MeasurementService;

@RestController
@RequestMapping("/api/v1")
public class MeasurementController {

    private final MeasurementService measurementService;

    public MeasurementController(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    @PostMapping("/measurements")
    @SecurityRequirement(name = "agentKey")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MeasurementResponse> record(
            @AuthenticationPrincipal Long machineId, @Valid @RequestBody MeasurementRequest request) {
        return measurementService.record(machineId, request);
    }

    @GetMapping("/machines/{id}/measurements")
    public List<MeasurementResponse> history(
            @PathVariable Long id,
            @RequestParam MetricType metric,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return measurementService.history(id, metric, from, to);
    }
}
