package com.raven.aiot.application;

import com.raven.aiot.domain.telemetry.TelemetryAggregatePoint;
import com.raven.aiot.domain.telemetry.TelemetryPoint;
import com.raven.aiot.infrastructure.timeseries.TimeSeriesRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class TelemetryQueryService {

    private static final long MAX_QUERY_MINUTES = 7 * 24 * 60;
    private static final Pattern WINDOW_PATTERN = Pattern.compile("^[1-9][0-9]*(s|m|h|d|w)$");

    private final TimeSeriesRepository timeSeriesRepository;

    public TelemetryQueryService(TimeSeriesRepository timeSeriesRepository) {
        this.timeSeriesRepository = timeSeriesRepository;
    }

    public List<TelemetryPoint> queryRaw(String deviceId, String metricCode, long minutes) {
        TimeRange range = timeRange(minutes);
        return timeSeriesRepository.queryRaw(deviceId, metricCode, range.start(), range.stop());
    }

    public List<TelemetryAggregatePoint> aggregateAverage(
            String deviceId,
            String metricCode,
            long minutes,
            String window
    ) {
        if (window == null || !WINDOW_PATTERN.matcher(window).matches()) {
            throw new IllegalArgumentException("Invalid window, expected values like 10s, 1m, 1h, 1d or 1w");
        }
        TimeRange range = timeRange(minutes);
        return timeSeriesRepository.aggregateAverage(deviceId, metricCode, range.start(), range.stop(), window);
    }

    private TimeRange timeRange(long minutes) {
        if (minutes <= 0 || minutes > MAX_QUERY_MINUTES) {
            throw new IllegalArgumentException("minutes must be between 1 and " + MAX_QUERY_MINUTES);
        }
        Instant stop = Instant.now();
        return new TimeRange(stop.minus(Duration.ofMinutes(minutes)), stop);
    }

    private record TimeRange(Instant start, Instant stop) {
    }
}
