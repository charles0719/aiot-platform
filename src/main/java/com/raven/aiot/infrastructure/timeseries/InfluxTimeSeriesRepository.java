package com.raven.aiot.infrastructure.timeseries;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.QueryApi;
import com.influxdb.client.WriteApiBlocking;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.query.FluxRecord;
import com.influxdb.query.FluxTable;
import com.raven.aiot.domain.telemetry.TelemetryAggregatePoint;
import com.raven.aiot.domain.telemetry.TelemetryPoint;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Repository
@ConditionalOnProperty(prefix = "aiot.timeseries", name = "backend", havingValue = "influxdb")
public class InfluxTimeSeriesRepository implements TimeSeriesRepository {

    private static final String MEASUREMENT = "telemetry_raw";
    private static final String VALUE_FIELD = "value";
    private static final String DIMENSION_PREFIX = "dim_";

    private final InfluxDBClient influxDBClient;
    private final InfluxDbProperties properties;

    public InfluxTimeSeriesRepository(InfluxDBClient influxDBClient, InfluxDbProperties properties) {
        this.influxDBClient = influxDBClient;
        this.properties = properties;
    }

    @Override
    public void save(TelemetryPoint point) {
        WriteApiBlocking writeApi = influxDBClient.getWriteApiBlocking();
        writeApi.writeRecord(WritePrecision.NS, toLineProtocol(point));
    }

    @Override
    public List<TelemetryPoint> queryRaw(String deviceId, String metricCode, Instant start, Instant stop) {
        String flux = """
                from(bucket: "%s")
                  |> range(start: time(v: "%s"), stop: time(v: "%s"))
                  |> filter(fn: (r) => r._measurement == "%s")
                  |> filter(fn: (r) => r._field == "%s")
                  |> filter(fn: (r) => r.device_id == "%s")
                  |> filter(fn: (r) => r.metric_code == "%s")
                  |> sort(columns: ["_time"])
                """.formatted(
                escapeFluxString(properties.getBucket()),
                start,
                stop,
                MEASUREMENT,
                VALUE_FIELD,
                escapeFluxString(deviceId),
                escapeFluxString(metricCode)
        );

        List<TelemetryPoint> result = new ArrayList<>();
        for (FluxTable table : queryApi().query(flux, properties.getOrg())) {
            for (FluxRecord record : table.getRecords()) {
                result.add(toTelemetryPoint(record));
            }
        }
        return result;
    }

    @Override
    public List<TelemetryAggregatePoint> aggregateAverage(
            String deviceId,
            String metricCode,
            Instant start,
            Instant stop,
            String window
    ) {
        String flux = """
                from(bucket: "%s")
                  |> range(start: time(v: "%s"), stop: time(v: "%s"))
                  |> filter(fn: (r) => r._measurement == "%s")
                  |> filter(fn: (r) => r._field == "%s")
                  |> filter(fn: (r) => r.device_id == "%s")
                  |> filter(fn: (r) => r.metric_code == "%s")
                  |> aggregateWindow(every: %s, fn: mean, createEmpty: false)
                  |> yield(name: "mean")
                """.formatted(
                escapeFluxString(properties.getBucket()),
                start,
                stop,
                MEASUREMENT,
                VALUE_FIELD,
                escapeFluxString(deviceId),
                escapeFluxString(metricCode),
                window
        );

        List<TelemetryAggregatePoint> result = new ArrayList<>();
        for (FluxTable table : queryApi().query(flux, properties.getOrg())) {
            for (FluxRecord record : table.getRecords()) {
                result.add(new TelemetryAggregatePoint(
                        valueAsString(record, "device_id"),
                        valueAsString(record, "metric_code"),
                        valueAsDouble(record.getValue()),
                        record.getTime()
                ));
            }
        }
        return result;
    }

    private QueryApi queryApi() {
        return influxDBClient.getQueryApi();
    }

    private String toLineProtocol(TelemetryPoint point) {
        StringBuilder line = new StringBuilder(MEASUREMENT);
        appendTag(line, "tenant_id", point.tenantId());
        appendTag(line, "product_key", point.productKey());
        appendTag(line, "device_id", point.deviceId());
        appendTag(line, "metric_code", point.metricCode());

        if (point.dimensions() != null) {
            new TreeMap<>(point.dimensions()).forEach((key, value) ->
                    appendTag(line, DIMENSION_PREFIX + key, value));
        }

        line.append(' ')
                .append(VALUE_FIELD)
                .append('=')
                .append(point.value())
                .append(' ')
                .append(toEpochNanos(point.eventTime()));
        return line.toString();
    }

    private TelemetryPoint toTelemetryPoint(FluxRecord record) {
        return new TelemetryPoint(
                valueAsString(record, "tenant_id"),
                valueAsString(record, "product_key"),
                valueAsString(record, "device_id"),
                valueAsString(record, "metric_code"),
                valueAsDouble(record.getValue()),
                record.getTime(),
                dimensions(record)
        );
    }

    private Map<String, String> dimensions(FluxRecord record) {
        Map<String, String> dimensions = new TreeMap<>();
        record.getValues().forEach((key, value) -> {
            if (key.startsWith(DIMENSION_PREFIX) && value != null) {
                dimensions.put(key.substring(DIMENSION_PREFIX.length()), value.toString());
            }
        });
        return dimensions;
    }

    private void appendTag(StringBuilder line, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        line.append(',')
                .append(escapeTag(key))
                .append('=')
                .append(escapeTag(value));
    }

    private long toEpochNanos(Instant instant) {
        return Math.addExact(Math.multiplyExact(instant.getEpochSecond(), 1_000_000_000L), instant.getNano());
    }

    private String escapeTag(String value) {
        return value.replace("\\", "\\\\")
                .replace(" ", "\\ ")
                .replace(",", "\\,")
                .replace("=", "\\=");
    }

    private String escapeFluxString(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String valueAsString(FluxRecord record, String key) {
        Object value = record.getValueByKey(key);
        return value == null ? null : value.toString();
    }

    private double valueAsDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(value.toString());
    }
}
