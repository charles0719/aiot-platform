# AIoT Platform

这是一个标准 AIoT 项目骨架，目标不是做满所有业务，而是把一个面试里能讲清楚、后续也能继续扩展的主链路搭出来。

当前项目重点覆盖三件事：

1. 设备与测点上报链路
2. 规则引擎的判断与动作触发模型
3. 时序数据库的建模思路、接口抽象与 InfluxDB 落地

## 1. 项目目标

一个典型 AIoT 平台，最核心的链路通常是：

`设备上报 -> 协议接入 -> 设备鉴权 -> 数据标准化 -> 时序落库 -> 规则计算 -> 告警/事件/联动`

这个项目当前先把中间最关键的“标准化后平台处理层”做出来：

- 设备注册信息查询
- 测点数据接收
- 规则命中判断
- 时序数据存储抽象
- 告警动作输出

如果后面继续扩展，可以再加：

- MQTT / EMQX / Kafka 接入
- 设备影子
- OTA 升级
- 实时计算
- 大屏看板
- 告警中心
- 工单系统

## 2. 当前目录结构

```text
aiot-platform
├── docs
│   ├── architecture.md
│   ├── rule-engine.md
│   └── timeseries-design.md
├── sql
│   ├── relational-schema.sql
│   └── timeseries-schema.sql
├── src/main/java/com/raven/aiot
│   ├── application
│   ├── domain
│   ├── infrastructure
│   └── interfaces
└── README.md
```

分层思路是：

- `domain`
  放设备、规则、测点这些核心领域对象
- `application`
  放业务编排，比如“接收一个测点后如何处理”
- `infrastructure`
  放设备注册、规则存储、时序库访问这些实现细节
- `interfaces`
  放 HTTP 接口，后续也可以扩成 MQTT、gRPC、消息消费入口

## 3. 代码里现在已经有的链路

### 3.1 设备注册

当前用 `InMemoryDeviceRegistry` 模拟设备注册中心。

职责是：

- 根据 `deviceId` 查询设备
- 补全 `tenantId`
- 补全 `productKey`
- 补全 `siteId`
- 补全设备标签

真实项目里，这一层通常会接：

- MySQL 设备主数据表
- Redis 设备缓存
- 鉴权令牌或设备密钥

### 3.2 测点上报

入口：

- `POST /api/telemetry/ingest`

请求示例：

```json
{
  "deviceId": "sensor-1001",
  "metricCode": "temperature",
  "value": 36.5,
  "eventTime": "2026-07-01T10:30:00Z",
  "dimensions": {
    "floor": "3",
    "zone": "A"
  }
}
```

当前处理逻辑：

1. 根据 `deviceId` 找设备
2. 组装标准化 `TelemetryPoint`
3. 写入时序仓储接口
4. 按 `tenantId + productKey + metricCode` 找规则
5. 执行规则判断
6. 返回触发结果

主逻辑在：

- `TelemetryIngestionService`

### 3.3 时序查询与 InfluxDB 集成

当前项目把时序存储抽象成 `TimeSeriesRepository`，提供三类能力：

- 写入测点
- 查询原始点位
- 按时间窗口做平均聚合

默认后端是 `logging`，这样本地不依赖 InfluxDB 也能直接启动；如果要接 InfluxDB，只需要把配置改成：

```yaml
aiot:
  timeseries:
    backend: influxdb
```

当前 InfluxDB 建模：

- measurement: `telemetry_raw`
- tags: `tenant_id`、`product_key`、`device_id`、`metric_code`、`dim_*`
- field: `value`
- time: `event_time`

这样保持的是 AIoT 通用长表模型，而不是把接口写死成温度、湿度、电压几个固定字段。

查询接口：

- `GET /api/telemetry/raw?deviceId=sensor-1001&metricCode=temperature&minutes=60`
- `GET /api/telemetry/avg?deviceId=sensor-1001&metricCode=temperature&minutes=60&window=1m`

其中 `window` 目前限制为 `10s / 1m / 1h / 1d / 1w` 这一类标准窗口格式，避免把外部输入直接拼到 Flux 查询里。

### 3.4 规则判断

当前规则模型是：

- `RuleDefinition`
- `RuleCondition`
- `RuleAction`

例如：

- 温度 `>= 35`
- 功率 `> 5000`

如果命中，就触发动作：

- 创建告警
- 发布事件
- 回调 webhook

这套设计的重点不是复杂语法，而是先把规则结构抽象对：

- 规则头
- 条件
- 动作

后续你再把判断器替换成 Drools、Aviator、QLExpress、Flink CEP 都很自然。

## 4. 标准 AIoT 项目应该怎么搭

如果你是从 0 到 1 搭一个 AIoT 平台，建议按下面的模块拆：

### 4.1 设备中心

负责：

- 设备注册
- 产品定义
- 设备密钥
- 设备标签
- 设备状态
- 在线离线

关系表通常有：

- `iot_product`
- `iot_device`
- `iot_device_tag`
- `iot_device_attr`

### 4.2 协议接入层

负责：

- MQTT
- HTTP
- TCP
- Modbus
- OPC UA
- LoRaWAN

这一层主要把不同协议的原始报文，统一转成平台内部标准消息，例如：

```json
{
  "tenantId": "tenant-a",
  "productKey": "env-sensor-v1",
  "deviceId": "sensor-1001",
  "metricCode": "temperature",
  "value": 36.5,
  "eventTime": "2026-07-01T10:30:00Z"
}
```

### 4.3 时序数据层

负责：

- 遥测数据
- 状态快照
- 聚合报表
- 历史查询

这部分最适合 TSDB，不建议直接把高频原始点位全塞 MySQL。

### 4.4 规则引擎

负责：

- 阈值告警
- 区间告警
- 连续 N 次异常
- 设备联动
- 事件派发

### 4.5 告警与事件中心

负责：

- 告警生成
- 告警恢复
- 告警压缩
- 告警通知
- 工单联动

### 4.6 应用层

负责：

- 能耗管理
- 环境监测
- 预测性维护
- 设备巡检
- AI 识别结果回传

## 5. 规则引擎怎么用

AIoT 里规则引擎一般不是为了“炫技”，而是为了解决：

- 规则很多，不能全写死
- 业务人员需要可配置
- 不同租户规则不同
- 同一测点在不同场景判定不同

常见做法分三档：

### 5.1 简单阈值规则

最常见，也最容易落地。

例如：

- 温度大于 35 度告警
- 湿度小于 20 告警
- 电流大于额定值 1.2 倍告警

这一类规则完全可以用数据库表驱动：

- `rule_definition`
- `rule_condition`
- `rule_action`

优点：

- 简单稳定
- 查询快
- 好维护

### 5.2 表达式规则

如果业务要更灵活，可以引入表达式引擎：

- Aviator
- QLExpress
- SpEL

例如：

```text
temperature > 35 && humidity < 30
```

或者：

```text
active_power > rated_power * 1.2
```

优点：

- 灵活
- 不需要每种规则都写 Java 代码

缺点：

- 表达式治理难度上升
- 调试和灰度发布要更小心

### 5.3 复杂事件规则

如果要处理：

- 连续 5 分钟超温
- 10 分钟内 3 次震动异常
- A 设备离线后 B 设备也异常

这类更适合：

- Flink CEP
- Drools
- 自研状态机

所以面试里最好不要一上来就说“AIoT 一定要上 Drools”。  
真实项目里，大多数先从阈值规则开始，复杂到一定程度再引入 CEP。

## 6. 时序数据库为什么要用

AIoT 数据有几个明显特点：

- 写入频率高
- 以时间为核心查询条件
- 大量按设备、测点、时间段检索
- 常做聚合，比如分钟均值、小时峰值

所以 TSDB 的优势很明显：

- 高写入吞吐
- 压缩率高
- 天然支持时间窗口查询
- 聚合函数更强

常见选型：

- InfluxDB
- TimescaleDB
- TDengine
- IoTDB
- ClickHouse

如果你问“企业里怎么选”，可以简单这样分：

- 中小项目：`InfluxDB / TimescaleDB`
- 偏国产 IoT 场景：`TDengine / IoTDB`
- 大规模分析型场景：`ClickHouse`

## 7. 时序表怎么设计

AIoT 项目通常不是只设计一张表。

建议最少分三层：

### 7.1 原始测点表

记录设备原始上报值。

核心字段：

- `tenant_id`
- `product_key`
- `device_id`
- `metric_code`
- `event_time`
- `value`
- `quality`
- `trace_id`

### 7.2 最新快照表

记录每个设备每个测点的最新值。

用途：

- 设备详情页最新状态
- 大屏当前值
- 告警判断时快速读取当前上下文

### 7.3 聚合统计表

按分钟、小时、天预聚合。

例如：

- `avg_value`
- `max_value`
- `min_value`
- `sum_value`
- `sample_count`

这样查报表就不用每次扫原始海量数据。

## 8. 关系库和时序库怎么配合

最稳妥的做法是：

- 设备、产品、规则、告警配置放关系库
- 原始遥测、聚合遥测放时序库

也就是：

- `MySQL/PostgreSQL`
  放元数据和交易型数据
- `TSDB`
  放高频时间序列

这比全塞一个库里更合理。

## 9. 你可以怎么讲这个项目

如果你后面要把这个项目讲成自己的，我建议你这样组织：

“我做的是一个标准 AIoT 平台骨架，围绕设备接入后的平台处理层展开。核心链路是设备上报数据后，先做设备识别和标准化，再写入时序存储，同时进入规则引擎做实时判断。规则引擎不是写死在代码里，而是按动作、条件、动作执行器解耦；时序层则按原始点位、最新快照和聚合统计三层建模，这样既能抗高频写入，也能支持实时查询和报表分析。” 

如果继续展开：

“我在设计上把关系型元数据和时序数据分开，设备、产品、规则、告警模板放 MySQL，遥测点位放 TSDB。规则引擎先从阈值规则做起，保留向表达式规则和 CEP 演进的空间。”

## 10. 下一步可以怎么扩

这个骨架后续最值得补的是：

1. 接入 MQTT Broker
2. 用真实 TSDB 实现 `TimeSeriesRepository`
3. 把规则仓储改成数据库驱动
4. 增加告警表和告警状态机
5. 增加设备影子和命令下发
6. 增加分钟聚合任务和离线分析

更详细的设计展开见：

- [docs/architecture.md](docs/architecture.md)
- [docs/rule-engine.md](docs/rule-engine.md)
- [docs/timeseries-design.md](docs/timeseries-design.md)
