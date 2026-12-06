# Kafka vs RocketMQ 使用场景对比

## 一、能力对比大表

| 维度 | Kafka | RocketMQ | 结论 |
|---|---|---|---|
| **事务消息** | 无原生事务消息（事务=跨分区原子写，不是业务事务语义） | ✅ half 消息 + 本地事务回查 | **分布式事务场景选 RocketMQ** |
| **延迟消息** | 无原生（需自行按 topic 分级/时间轮） | ✅ 原生延迟级别（5.x 支持任意精度） | 超时关单/逾期提醒选 RocketMQ |
| **消息重试** | 无内置重试主题（消费失败自行处理/靠 offset 提交策略） | ✅ 重试队列 + 死信队列（%RETRY%/%DLQ%） | 业务消息需要精细重试选 RocketMQ |
| **消息回溯** | ✅ 按 offset/时间戳重置（强项） | ✅ 按时间戳 | 重新消费历史数据 Kafka 更顺手 |
| **顺序消息** | 分区内有序（按 key 分区） | ✅ 顺序消息（MessageQueueSelector） | 都可做；Kafka 更自然 |
| **吞吐量** | **百万级/s**（零拷贝+批量+页缓存） | 十万级/s | 日志/流处理选 Kafka |
| **生态** | Kafka Streams/Connect/Flink 天然集成 | 事务/延迟/轨迹更贴业务 | 数据管道选 Kafka，业务消息选 RocketMQ |
| **客户端** | 多语言极成熟 | Java 为主 | — |
| **运维** | 依赖 ZK(KRaft 后内置)、分区再均衡复杂 | NameServer 轻量、架构简单 | — |

## 二、在本案例三个项目中的典型场景

| 场景 | 推荐队列 | 理由 |
|---|---|---|
| ERP 凭证过账 → 数仓/报表同步 | **Kafka** | 大吞吐、下游可回溯重放、流处理聚合 |
| ERP 凭证过账 → 金税开票（需可靠+重试+事务） | **RocketMQ 事务消息** | 与业务原子绑定，失败重试+死信 |
| ERP 费用审批超时提醒 | **RocketMQ 延迟消息** | 原生延迟，超时自动投递 |
| 信贷 放款指令 → 支付渠道（资金安全） | **RocketMQ 事务消息** | 占用额度+建借据+发消息原子性 |
| 信贷 还款结果 → 额度释放（顺序） | RocketMQ 顺序消息 / Kafka 按 key 分区 | 同一借据必须顺序处理 |
| 信贷 逾期提醒（账期后第 N 天） | **RocketMQ 延迟消息** | 原生延迟级别 |
| 用户行为埋点/实时风控特征计算 | **Kafka** | 高吞吐 + Flink 流计算生态 |

## 三、本项目代码接入

- 领域事件发布：`messaging.type=local`（Spring 进程内）→ `kafka`（KafkaDomainEventPublisher，topic=erp-domain-events）。
- 集成事件（跨系统）：本地消息表 `t_outbox` → `messaging.type=kafka` 时由 KafkaMessageSender 投递（此时"消息表"退化为重试保障层，仍是推荐做法：**DB 原子性 + MQ 投递**双保险）。
- 切换只需改 application.yml，业务代码零改动（端口-适配器模式的价值）。

## 四、RocketMQ 事务消息代码附录（信贷放款场景示意）

```java
// 1) 发送 half 消息
Message msg = new Message("loan_disburse_topic", loanNo,
        JSON.toJSONString(new DisburseRequested(loanNo, amount)));
TransactionSendResult r = producer.sendMessageInTransaction(msg, loanNo);

// 2) 本地事务执行（同一方法内）
public LocalTransactionState executeLocalTransaction(Message msg, Object arg) {
    String loanNo = (String) arg;
    try {
        creditLineService.occupy(loanNo, amount);      // 占用额度（乐观锁+分布式锁）
        loanService.createAndDisburse(loanNo, amount); // 建借据+生成还款计划
        return LocalTransactionState.COMMIT_MESSAGE;   // 本地事务成功 → 消息可见
    } catch (Exception e) {
        return LocalTransactionState.ROLLBACK_MESSAGE; // 失败 → half 消息丢弃
    }
}

// 3) 回查（Broker 未收到确认时兜底）
public LocalTransactionState checkLocalTransaction(MessageExt msg) {
    return loanRepository.existsDisbursed(msg.getKeys())
            ? LocalTransactionState.COMMIT_MESSAGE
            : LocalTransactionState.ROLLBACK_MESSAGE;
}

// 4) 消费方幂等：t_idempotent 唯一索引 或 支付流水号唯一约束
```

## 五、消费端幂等清单（两个队列通用）

1. 唯一键幂等：消息业务键（bizNo+状态）建唯一索引，insert-or-ignore；
2. 状态机幂等：处理前校验目标状态是否已到达（如凭证已生成）；
3. 版本号幂等：带 version 的更新语句，旧版本直接 ACK 跳过；
4. 处理记录表：记录 messageKey 已处理，重复消息直接 ACK。
