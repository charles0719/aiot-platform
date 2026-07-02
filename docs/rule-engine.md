# Rule Engine Design

## 1. 为什么 AIoT 需要规则引擎

AIoT 里最常见的实时处理需求就是：

- 阈值告警
- 状态判断
- 事件联动
- 条件组合

如果全部写死：

- 扩展慢
- 维护成本高
- 多租户差异化难做

所以一般会把规则抽象成：

- 规则头
- 条件集
- 动作集

## 2. 当前项目里的模型

### 2.1 RuleDefinition

表示一条完整规则：

- 规则归属租户
- 规则名称
- 产品模型
- 是否启用
- 条件集合
- 动作集合

### 2.2 RuleCondition

表示一个条件：

- `metricCode`
- `operator`
- `threshold`

例如：

- `temperature >= 35`
- `active_power > 5000`

### 2.3 RuleAction

表示命中后要做什么：

- 创建告警
- 发 webhook
- 发事件
- 写设备影子
- 下发控制命令

## 3. 推荐的数据库设计

### rule_definition

```sql
id bigint
tenant_id varchar(64)
rule_name varchar(128)
product_key varchar(64)
enabled tinyint
priority int
created_at datetime
updated_at datetime
```

### rule_condition

```sql
id bigint
rule_id bigint
metric_code varchar(64)
operator varchar(16)
threshold_value decimal(18,6)
logic_group varchar(32)
```

### rule_action

```sql
id bigint
rule_id bigint
action_type varchar(32)
action_config json
```

## 4. 规则判断的几种演进方式

### 第一阶段：阈值规则

最稳，最适合项目初期。

### 第二阶段：表达式规则

把条件变成表达式：

```text
temperature > 35 && humidity < 30
```

### 第三阶段：复杂事件规则

用于处理连续事件、窗口事件、关联事件。

例如：

- 5 分钟内连续 3 次超限
- A 设备离线后 B 设备也告警

## 5. 实战建议

不要一开始就做成 Drools 大平台。

更合理的路径是：

1. 先做阈值规则
2. 再支持表达式
3. 真有复杂事件需求再接 CEP

这是因为 AIoT 项目 80% 的规则，前两层就够了。
