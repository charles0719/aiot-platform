package com.raven.aiot.infrastructure.timeseries;

import com.raven.aiot.domain.telemetry.TelemetryPoint;
import com.raven.aiot.domain.telemetry.TelemetryAggregatePoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "aiot.timeseries", name = "backend", havingValue = "logging", matchIfMissing = true)
public class LoggingTimeSeriesRepository implements TimeSeriesRepository {

    private static final Logger log = LoggerFactory.getLogger(LoggingTimeSeriesRepository.class);

    @Override
    public void save(TelemetryPoint point) {
        log.info("Persist telemetry: deviceId={}, metric={}, value={}, eventTime={}",
                point.deviceId(), point.metricCode(), point.value(), point.eventTime());
    }

    @Override
    public List<TelemetryPoint> queryRaw(String deviceId, String metricCode, Instant start, Instant stop) {
        log.info("Query raw telemetry skipped by logging backend: deviceId={}, metric={}, start={}, stop={}",
                deviceId, metricCode, start, stop);
        return List.of();
    }

    @Override
    public List<TelemetryAggregatePoint> aggregateAverage(
            String deviceId,
            String metricCode,
            Instant start,
            Instant stop,
            String window
    ) {
        log.info("Query aggregate telemetry skipped by logging backend: deviceId={}, metric={}, start={}, stop={}, window={}",
                deviceId, metricCode, start, stop, window);
        return List.of();
    }
}
