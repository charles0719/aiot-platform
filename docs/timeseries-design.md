# Time-Series Design

## 1. 为什么不能只用 MySQL

AIoT 遥测数据的特点：

- 写入频率高
- 时间序列查询多
- 聚合查询多
- 数据量增长快

如果直接全塞 MySQL：

- 索引会越来越重
- 大范围时间查询会变慢
- 聚合扫描成本高

## 2. 推荐的三层模型

### 2.1 原始遥测表

保存完整上报值。

字段建议：

- `tenant_id`
- `product_key`
- `device_id`
- `metric_code`
- `event_time`
- `ingest_time`
- `value_double`
- `value_text`
- `quality_code`
- `trace_id`

### 2.2 最新快照表

只保存每个设备测点的最新值。

字段建议：

- `device_id`
- `metric_code`
- `latest_value`
- `latest_time`
- `status`

### 2.3 聚合统计表

按分钟、小时、天维度保存统计值。

字段建议：

- `bucket_time`
- `tenant_id`
- `device_id`
- `metric_code`
- `min_value`
- `max_value`
- `avg_value`
- `sum_value`
- `sample_count`

## 3. 一种典型建模方式

### InfluxDB

measurement:

- `telemetry_raw`

tags:

- `tenant_id`
- `product_key`
- `device_id`
- `metric_code`
- `site_id`

fields:

- `value`
- `quality_code`

time:

- `event_time`

如果落到当前 `aiot-platform` 项目里，我建议按下面的约束实现：

- measurement 固定为 `telemetry_raw`
- tag 固定保留 `tenant_id`、`product_key`、`device_id`、`metric_code`
- 动态维度统一写成 `dim_*` tag，比如 `dim_floor=3`
- field 先只保留 `value`

这样做的原因：

- 保持通用长表模型，不和某个设备产品耦合
- 查询条件稳定，便于按设备、测点、租户筛选
- 维度还能扩展，但不会把所有字段都塞成 JSON 黑盒

对应查询能力建议至少保留两类：

- 原始点位查询：最近 N 分钟某设备某测点的数据
- 时间窗口聚合：最近 N 分钟按 `1m / 5m / 1h` 求平均值

实现时要注意两点：

- line protocol 里的 tag 值需要转义空格、逗号、等号
- Flux 里的字符串和窗口参数要先校验，不能直接把外部输入原样拼进去

### TimescaleDB / PostgreSQL

一张 hypertable：

```sql
tenant_id
product_key
device_id
metric_code
event_time
value
quality_code
dimensions jsonb
```

按 `event_time` 做 hypertable，按 `tenant_id` 或 `device_id` 做分区键。

### TDengine

超级表适合 AIoT：

- 超级表定义公共列
- 子表按设备拆分
- 标签放租户、产品、站点

## 4. 表设计要点

### 不要把所有测点拆成宽表列

不建议：

```text
device_id | temperature | humidity | pressure | power | ...
```

原因：

- 产品模型不统一
- 测点扩展困难
- 动态字段很多

更合理的是“长表模型”：

```text
device_id | metric_code | event_time | value
```

### 维度字段单独处理

常见维度：

- 租户
- 产品
- 站点
- 产线
- 区域

这些维度应该作为 tag 或索引字段，而不是全放 JSON。

### 冷热分层

推荐：

- 7 天热数据
- 30 天温数据
- 180 天冷数据
- 更久归档到对象存储或离线仓

## 5. 面试里怎么讲

“AIoT 遥测数据我会按原始点位、最新快照、聚合统计三层设计。原始点位用于追溯和算法分析，最新快照用于实时界面展示，聚合统计用于报表和趋势分析。存储上会把元数据放关系库，把高频时间序列放 TSDB，避免把高写入和后台管理查询混在一起。”

## 6. 船舶轨迹与电耗场景怎么做

场景：

- 每天约 `1e8` 条船舶上报
- 字段：`ship_id`、`event_time`、`longitude`、`latitude`、`speed`、`battery_level`
- 需要同时支持实时轨迹展示和月度电耗趋势分析

这个场景本质上有两类完全不同的查询：

- 点查型：某条船最近 1 小时轨迹
- 聚合型：某条船上个月电耗趋势

所以不要只建一张“原始表”就结束，至少要拆成三层。

### 6.1 三层存储建议

#### 原始轨迹表

保留完整轨迹点，支撑回放和故障追溯。

字段建议：

- `ship_id`
- `event_time`
- `longitude`
- `latitude`
- `speed`
- `battery_level`
- `ingest_time`

职责：

- 查询某条船最近 1 小时轨迹
- 某天或某段时间的轨迹回放
- 作为聚合计算的明细来源

#### 最新状态表

只存每条船的最新一条状态。

字段建议：

- `ship_id`
- `latest_time`
- `longitude`
- `latitude`
- `speed`
- `battery_level`

职责：

- 地图首屏实时点位
- 船舶列表页最新状态
- 轨迹页首次打开时的最新位置

这个表不一定要放 TSDB，也可以放 Redis 或关系库。

#### 分钟 / 小时聚合表

按窗口预聚合电量和速度，避免月度趋势查询直接扫几百万条明细。

字段建议：

- `bucket_time`
- `ship_id`
- `min_battery_level`
- `max_battery_level`
- `avg_battery_level`
- `avg_speed`
- `sample_count`

职责：

- 最近 7 天按分钟看趋势
- 最近 30 天按小时或按天看电耗趋势
- 报表、看板、统计分析

### 6.2 两个需求分别怎么支持

#### 某条船最近 1 小时轨迹实时展示

核心查询条件非常固定：

- `where ship_id = ?`
- `and event_time >= now() - 1h`
- `order by event_time`

这个查询能不能快，关键不是“建很多索引”，而是让存储天然按时间和船号组织。

推荐做法：

- 原始轨迹放 TSDB
- `ship_id` 作为 tag / 分区维度 / 子表键
- `event_time` 作为时间主轴
- 返回时只查 `longitude`、`latitude`、`speed`、`battery_level`

如果用 InfluxDB：

- measurement：`ship_track_raw`
- tag：`ship_id`
- field：`longitude`、`latitude`、`speed`、`battery_level`
- time：`event_time`

查询特点：

- 只扫某条船最近 1 小时
- 时序库天然按时间范围过滤
- 不需要像关系库那样维护很多二级索引

如果担心地图刷新频繁，可以加两层优化：

- Redis 缓存最近 5 到 10 分钟轨迹点
- 首屏先查最新状态表，再异步拉完整 1 小时轨迹

#### 某条船上个月电耗趋势历史分析

这个需求不应该直接扫原始表做整月计算。原因很简单：

- 1 条船一个月可能几十万到上百万点
- 多船同时分析会把查询代价迅速放大

推荐做法：

- 原始点位持续写入
- 同步或异步生成 `1m`、`1h` 聚合
- 趋势页面优先读聚合表

如果“电耗”定义为电量差分，可以有两种实现：

1. 写入时预计算：
   每次接到新点位，和上一条 `battery_level` 做差，写入 `battery_cost`
2. 聚合时计算：
   按时间窗口取 `max(battery_level) - min(battery_level)` 或做相邻点差分汇总

在业务上更稳的做法通常是：

- 原始表保留 `battery_level`
- 聚合层产出 `battery_cost`

这样后续你改电耗算法时，不需要回写原始表。

### 6.3 用 InfluxDB、TimescaleDB、TDengine 怎么选

#### InfluxDB

适合：

- 纯时序写入很重
- 查询模式比较固定
- 主要做单设备时间范围查询、聚合、趋势图

优点：

- 建模直接，写入和时间窗口聚合都顺手
- tag / field 模型很贴近这类遥测数据
- 做“某条船最近 1 小时轨迹”很自然

注意点：

- `ship_id` 作为 tag 会有较高基数，但这是这个场景里值得保留的查询主键
- 不要再把 `order_no`、`request_id` 这类更离散的字段继续放 tag
- 月度趋势最好依赖 downsampling 或聚合结果，不要次次扫原始点

#### TimescaleDB

适合：

- 除了时序，还要做很多关系关联
- 想同时利用 PostgreSQL 生态
- 后面可能需要地理空间能力，例如 PostGIS

优点：

- SQL 能力强，做复杂分析和多表关联舒服
- `hypertable + (ship_id, event_time desc)` 很适合单船轨迹查询
- 做连续聚合、压缩、冷热分层比较成熟

这个场景里，如果你后续很可能做：

- 船舶档案表关联
- 航线表关联
- 港口、电子围栏、空间相交分析

那 TimescaleDB 往往比 InfluxDB 更顺手。

#### TDengine

适合：

- 典型 IoT / 设备采集
- 超多设备、结构稳定、写入密集
- 想用超级表 + 子表模型

优点：

- 按设备拆子表的模型和“每条船一条时间线”比较贴合
- 设备维度查询天然直观

限制点：

- 复杂分析和生态灵活度通常不如 PostgreSQL 系
- 如果后面要做很多业务关联，开发体验可能不如 TimescaleDB

### 6.4 这个需求下我更推荐什么

如果你的核心就是：

- 实时轨迹
- 电量趋势
- 单船维度查询为主
- 应用侧关系查询不复杂

优先推荐：

- `InfluxDB`

如果你的后续规划里明确有：

- 船舶主数据关联
- 航线、港口、告警、工单多表分析
- 地理围栏、空间范围检索

优先推荐：

- `TimescaleDB + PostgreSQL/PostGIS`

一句话总结：

- 纯时序展示型，InfluxDB 更省心
- 时序 + 关系 + 空间一体化，TimescaleDB 更稳

### 6.5 索引、标签、分区怎么建

#### InfluxDB 建模建议

- measurement：`ship_track_raw`
- tags：`ship_id`
- fields：`longitude`、`latitude`、`speed`、`battery_level`
- time：`event_time`

为什么这样拆：

- `ship_id` 是高频过滤条件，必须进 tag
- 经纬度、航速、电量是数值指标，应该放 field
- 时间戳天然就是主维度，不单独“建索引”

如果要做冷热分层：

- 原始轨迹保留 7 到 30 天
- 小时聚合保留 6 到 12 个月
- 天聚合保留 2 到 3 年

#### TimescaleDB 索引建议

表结构可以这样理解：

```sql
create table ship_track_raw (
  ship_id text not null,
  event_time timestamptz not null,
  longitude double precision not null,
  latitude double precision not null,
  speed double precision,
  battery_level double precision
);
```

核心动作：

- 先转成 hypertable，时间列用 `event_time`
- 空间分片维度优先考虑 `ship_id`
- 建复合索引：`(ship_id, event_time desc)`

为什么是这个索引：

- 单船最近 1 小时轨迹，本质就是按 `ship_id` 过滤，再按时间倒序/顺序扫
- 把 `event_time` 放复合索引第二列，能直接命中这个访问路径

如果月度趋势主要按船查：

- 保留 `ship_id + bucket_time` 的聚合表索引

如果经常按区域找船：

- 再额外考虑空间索引，不要把“按船查轨迹”和“按区域查船”混成同一套索引思路

#### TDengine 建模建议

- 超级表：`ship_track`
- tag：`ship_id`
- 列：`ts`、`longitude`、`latitude`、`speed`、`battery_level`
- 每条船对应子表

这样单船轨迹查询就是天然单时间线扫描。

### 6.6 实时数据库接入落地建议

服务链路建议：

1. 采集端把船舶数据写入消息队列
2. 实时写服务消费后写入 TSDB 原始表
3. 同步更新最新状态表
4. 异步任务生成 `1m / 1h / 1d` 聚合
5. 轨迹页面查原始表 + 最新状态
6. 趋势页面优先查聚合表

这样做的好处：

- 写链路和查链路解耦
- 实时展示和历史分析不会互相拖累
- 原始数据、快照数据、聚合数据职责清楚

## 7. 当前项目里的落地建议

如果是这个 demo 继续往下做，我会让接口层只认通用遥测模型：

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

而不是把接口写死成：

- `temperature`
- `humidity`
- `voltage`

因为真实 AIoT 平台面对的是多产品、多测点模型，固定宽字段 demo 只能说明 InfluxDB 能写入，说明不了平台抽象是否合理。
