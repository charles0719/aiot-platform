package com.raven.aiot.domain.rule;

import java.util.List;

public record RuleDefinition(
        String ruleId,
        String tenantId,
        String ruleName,
        String productKey,
        boolean enabled,
        List<RuleCondition> conditions,
        List<RuleAction> actions
) {
}
