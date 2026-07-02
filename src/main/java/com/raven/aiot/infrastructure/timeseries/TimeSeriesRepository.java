package com.raven.aiot.infrastructure.timeseries;

import com.raven.aiot.domain.telemetry.TelemetryPoint;
import com.raven.aiot.domain.telemetry.TelemetryAggregatePoint;

import java.time.Instant;
import java.util.List;

public interface TimeSeriesRepository {

    void save(TelemetryPoint point);

    List<TelemetryPoint> queryRaw(String deviceId, String metricCode, Instant start, Instant stop);

    List<TelemetryAggregatePoint> aggregateAverage(String deviceId, String metricCode, Instant start, Instant stop, String window);
}
