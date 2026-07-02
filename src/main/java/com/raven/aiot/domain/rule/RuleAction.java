package com.raven.aiot.domain.rule;

import java.util.Map;

public record RuleAction(
        RuleActionType actionType,
        Map<String, String> parameters
) {
}
