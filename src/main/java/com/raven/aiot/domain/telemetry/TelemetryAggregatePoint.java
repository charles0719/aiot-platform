package com.raven.aiot.domain.telemetry;

import java.time.Instant;

public record TelemetryAggregatePoint(
        String deviceId,
        String metricCode,
        double avgValue,
        Instant windowTime
) {
}
