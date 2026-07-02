package com.raven.aiot.infrastructure.rule;

import com.raven.aiot.domain.rule.RuleDefinition;

import java.util.List;

public interface RuleRepository {

    List<RuleDefinition> findEnabledRules(String tenantId, String productKey, String metricCode);
}
