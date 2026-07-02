package com.raven.aiot.interfaces.http;

import com.raven.aiot.application.RuleEvaluationResult;
import com.raven.aiot.application.TelemetryCommand;
import com.raven.aiot.application.TelemetryIngestionService;
import com.raven.aiot.application.TelemetryQueryService;
import com.raven.aiot.domain.telemetry.TelemetryAggregatePoint;
import com.raven.aiot.domain.telemetry.TelemetryPoint;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {

    private final TelemetryIngestionService telemetryIngestionService;
    private final TelemetryQueryService telemetryQueryService;

    public TelemetryController(
            TelemetryIngestionService telemetryIngestionService,
            TelemetryQueryService telemetryQueryService
    ) {
        this.telemetryIngestionService = telemetryIngestionService;
        this.telemetryQueryService = telemetryQueryService;
    }

    @PostMapping("/ingest")
    public List<RuleEvaluationResult> ingest(@Valid @RequestBody TelemetryCommand command) {
        return telemetryIngestionService.ingest(command);
    }

    @GetMapping("/raw")
    public List<TelemetryPoint> queryRaw(
            @RequestParam String deviceId,
            @RequestParam String metricCode,
            @RequestParam(defaultValue = "60") long minutes
    ) {
        return telemetryQueryService.queryRaw(deviceId, metricCode, minutes);
    }

    @GetMapping("/avg")
    public List<TelemetryAggregatePoint> aggregateAverage(
            @RequestParam String deviceId,
            @RequestParam String metricCode,
            @RequestParam(defaultValue = "60") long minutes,
            @RequestParam(defaultValue = "1m") String window
    ) {
        return telemetryQueryService.aggregateAverage(deviceId, metricCode, minutes, window);
    }
}
