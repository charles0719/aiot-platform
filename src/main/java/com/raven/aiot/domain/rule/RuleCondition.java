package com.raven.aiot.domain.rule;

public record RuleCondition(
        String metricCode,
        Operator operator,
        double threshold
) {
}
