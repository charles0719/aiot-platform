create table iot_product (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null,
    product_key varchar(64) not null,
    product_name varchar(128) not null,
    protocol_type varchar(32) not null,
    created_at datetime not null,
    updated_at datetime not null,
    unique key uk_tenant_product (tenant_id, product_key)
);

create table iot_device (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null,
    product_key varchar(64) not null,
    device_id varchar(64) not null,
    site_id varchar(64) not null,
    device_name varchar(128) not null,
    device_status varchar(32) not null,
    secret_key varchar(128),
    created_at datetime not null,
    updated_at datetime not null,
    unique key uk_tenant_device (tenant_id, device_id)
);

create table rule_definition (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null,
    rule_name varchar(128) not null,
    product_key varchar(64) not null,
    enabled tinyint not null default 1,
    priority int not null default 100,
    created_at datetime not null,
    updated_at datetime not null
);

create table rule_condition (
    id bigint primary key auto_increment,
    rule_id bigint not null,
    metric_code varchar(64) not null,
    operator varchar(16) not null,
    threshold_value decimal(18,6) not null,
    logic_group varchar(32),
    constraint fk_rule_condition_rule foreign key (rule_id) references rule_definition(id)
);

create table rule_action (
    id bigint primary key auto_increment,
    rule_id bigint not null,
    action_type varchar(32) not null,
    action_config json not null,
    constraint fk_rule_action_rule foreign key (rule_id) references rule_definition(id)
);

create table alert_record (
    id bigint primary key auto_increment,
    tenant_id varchar(64) not null,
    device_id varchar(64) not null,
    metric_code varchar(64) not null,
    rule_id bigint not null,
    severity varchar(16) not null,
    alert_status varchar(16) not null,
    trigger_time datetime not null,
    recover_time datetime,
    detail_json json,
    index idx_alert_device_time (device_id, trigger_time)
);
