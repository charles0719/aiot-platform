-- Example for TimescaleDB / PostgreSQL style design
create table telemetry_raw (
    tenant_id varchar(64) not null,
    product_key varchar(64) not null,
    device_id varchar(64) not null,
    metric_code varchar(64) not null,
    event_time timestamptz not null,
    ingest_time timestamptz not null default now(),
    value_double double precision,
    value_text varchar(256),
    quality_code varchar(16),
    dimensions jsonb,
    trace_id varchar(64)
);

-- In a real TimescaleDB deployment:
-- select create_hypertable('telemetry_raw', 'event_time');

create index idx_telemetry_raw_device_metric_time
    on telemetry_raw(device_id, metric_code, event_time desc);

create table telemetry_snapshot (
    tenant_id varchar(64) not null,
    device_id varchar(64) not null,
    metric_code varchar(64) not null,
    latest_time timestamptz not null,
    latest_value double precision,
    latest_quality varchar(16),
    dimensions jsonb,
    primary key (tenant_id, device_id, metric_code)
);

create table telemetry_agg_1m (
    bucket_time timestamptz not null,
    tenant_id varchar(64) not null,
    device_id varchar(64) not null,
    metric_code varchar(64) not null,
    min_value double precision,
    max_value double precision,
    avg_value double precision,
    sum_value double precision,
    sample_count bigint,
    primary key (bucket_time, tenant_id, device_id, metric_code)
);
