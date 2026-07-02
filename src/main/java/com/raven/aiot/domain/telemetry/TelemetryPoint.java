package com.raven.aiot.domain.telemetry;

import java.time.Instant;
import java.util.Map;

public record TelemetryPoint(
        String tenantId,
        String productKey,
        String deviceId,
        String metricCode,
        double value,
        Instant eventTime,
        Map<String, String> dimensions
) {
}
