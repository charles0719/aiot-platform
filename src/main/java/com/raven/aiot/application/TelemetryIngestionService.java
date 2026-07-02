package com.raven.aiot.application;

import com.raven.aiot.domain.device.Device;
import com.raven.aiot.domain.rule.Operator;
import com.raven.aiot.domain.rule.RuleAction;
import com.raven.aiot.domain.rule.RuleCondition;
import com.raven.aiot.domain.rule.RuleDefinition;
import com.raven.aiot.domain.telemetry.TelemetryPoint;
import com.raven.aiot.infrastructure.device.DeviceRegistry;
import com.raven.aiot.infrastructure.rule.RuleRepository;
import com.raven.aiot.infrastructure.timeseries.TimeSeriesRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class TelemetryIngestionService {

    private final DeviceRegistry deviceRegistry;
    private final RuleRepository ruleRepository;
    private final TimeSeriesRepository timeSeriesRepository;

    public TelemetryIngestionService(
            DeviceRegistry deviceRegistry,
            RuleRepository ruleRepository,
            TimeSeriesRepository timeSeriesRepository
    ) {
        this.deviceRegistry = deviceRegistry;
        this.ruleRepository = ruleRepository;
        this.timeSeriesRepository = timeSeriesRepository;
    }

    public List<RuleEvaluationResult> ingest(TelemetryCommand command) {
        Device device = deviceRegistry.findByDeviceId(command.deviceId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown deviceId: " + command.deviceId()));

        TelemetryPoint point = new TelemetryPoint(
                device.tenantId(),
                device.productKey(),
                device.deviceId(),
                command.metricCode(),
                command.value(),
                command.eventTime() == null ? Instant.now() : command.eventTime(),
                command.dimensions() == null ? device.tags() : command.dimensions()
        );

        timeSeriesRepository.save(point);

        List<RuleDefinition> candidateRules = ruleRepository.findEnabledRules(
                point.tenantId(), point.productKey(), point.metricCode());

        List<RuleEvaluationResult> results = new ArrayList<>();
        for (RuleDefinition rule : candidateRules) {
            if (matched(rule.conditions(), point.value(), point.metricCode())) {
                results.add(new RuleEvaluationResult(
                        rule.ruleId(),
                        rule.ruleName(),
                        mapActions(rule.actions())
                ));
            }
        }
        return results;
    }

    private boolean matched(List<RuleCondition> conditions, double value, String metricCode) {
        return conditions.stream()
                .filter(condition -> condition.metricCode().equals(metricCode))
                .allMatch(condition -> compare(value, condition.operator(), condition.threshold()));
    }

    private boolean compare(double actual, Operator operator, double expected) {
        return switch (operator) {
            case GT -> actual > expected;
            case GE -> actual >= expected;
            case LT -> actual < expected;
            case LE -> actual <= expected;
            case EQ -> Double.compare(actual, expected) == 0;
            case NE -> Double.compare(actual, expected) != 0;
        };
    }

    private List<String> mapActions(List<RuleAction> actions) {
        return actions.stream()
                .map(action -> action.actionType().name() + ":" + action.parameters())
                .toList();
    }
}
