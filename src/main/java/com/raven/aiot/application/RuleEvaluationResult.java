package com.raven.aiot.application;

import java.util.List;

public record RuleEvaluationResult(
        String ruleId,
        String ruleName,
        List<String> triggeredActions
) {
}
