package com.raven.aiot.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Map;

public record TelemetryCommand(
        @NotBlank String deviceId,
        @NotBlank String metricCode,
        @NotNull Double value,
        Instant eventTime,
        Map<String, String> dimensions
) {
}
