package com.raven.aiot.infrastructure.rule;

import com.raven.aiot.domain.rule.Operator;
import com.raven.aiot.domain.rule.RuleAction;
import com.raven.aiot.domain.rule.RuleActionType;
import com.raven.aiot.domain.rule.RuleCondition;
import com.raven.aiot.domain.rule.RuleDefinition;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class InMemoryRuleRepository implements RuleRepository {

    private final List<RuleDefinition> rules = List.of(
            new RuleDefinition(
                    "rule-temp-high",
                    "tenant-a",
                    "Temperature High Alarm",
                    "env-sensor-v1",
                    true,
                    List.of(new RuleCondition("temperature", Operator.GE, 35.0d)),
                    List.of(
                            new RuleAction(RuleActionType.CREATE_ALERT, Map.of("severity", "HIGH")),
                            new RuleAction(RuleActionType.PUBLISH_EVENT, Map.of("topic", "alert.temperature.high"))
                    )
            ),
            new RuleDefinition(
                    "rule-power-overload",
                    "tenant-a",
                    "Power Overload Alarm",
                    "power-meter-v2",
                    true,
                    List.of(new RuleCondition("active_power", Operator.GT, 5000.0d)),
                    List.of(
                            new RuleAction(RuleActionType.CREATE_ALERT, Map.of("severity", "CRITICAL")),
                            new RuleAction(RuleActionType.CALL_WEBHOOK, Map.of("url", "http://alarm-service/api/notify"))
                    )
            )
    );

    @Override
    public List<RuleDefinition> findEnabledRules(String tenantId, String productKey, String metricCode) {
        return rules.stream()
                .filter(RuleDefinition::enabled)
                .filter(rule -> rule.tenantId().equals(tenantId))
                .filter(rule -> rule.productKey().equals(productKey))
                .filter(rule -> rule.conditions().stream().anyMatch(condition -> condition.metricCode().equals(metricCode)))
                .toList();
    }
}
