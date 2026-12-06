# 高并发常见问题手册（以 ddd-erp 代码为锚点）

> 每一节都是"问题 → 方案对比 → 本项目落地代码 → 生产升级路径"。

## 1. 分布式事务

### 方案对比

| 方案 | 一致性 | 复杂度 | 适用场景 | 代价 |
|---|---|---|---|---|
| 2PC/XA | 强一致 | 中（依赖资源层） | 传统跨库短事务 | 同步阻塞、协调者单点、吞吐低 |
| TCC（Try-Confirm-Cancel） | 最终一致 | **高**（业务侵入大） | 资金类（支付/额度），要求每方实现三接口 | 空回滚/悬挂/幂等三大坑都要防 |
| SAGA（编排/协同） | 最终一致 | 中 | 长流程（下单→扣库存→扣款） | 需要补偿逻辑 + 状态机 |
| 本地消息表（事务性 Outbox） | 最终一致 | **低** | 单体/微服务都适用，本项目采用 | 消息表有写放大；需对账兜底 |
| RocketMQ 事务消息 | 最终一致 | 中 | 替代消息表，省一张表 | 依赖 RocketMQ；仍需消费幂等 |

### 本项目落地（ddd-erp）
- 代码：`infrastructure/outbox/`（OutboxService / OutboxRelay / MessageSender）
- 时序：业务+消息表**同一本地事务** → Relay 定时扫描 NEW → 投递 → SENT；失败指数退避，10 次进 DEAD 由对账介入。
- 三条铁律：① 消息表与业务同库同事务；② 投递是 at-least-once，**消费必须幂等**；③ 必须有对账任务兜底（死信 + 定期比对业务与消息）。
- 升级到 RocketMQ 事务消息：half 消息 → 本地事务 → commit/rollback，代码见 `docs/kafka-vs-rocketmq.md` 附录。
- 关联：**TCC 的三坑**在信贷项目提款场景注释中有讨论（额度占用 Try、放款 Confirm、冲正 Cancel）。

## 2. 分布式锁

### 演进路径
1. `SET key val` + `EXPIRE`（两步）→ 宕机死锁 ❌
2. `SET key val NX PX ttl`（一步原子）✓，但锁超时业务没跑完 → 互删
3. value=UUID，释放用 **Lua 校验再删**（是自己的锁才能删）✓
4. 看门狗：业务时长不定，Redisson 后台自动续期 ✓
5. 主从切换丢锁 → RedLock（多数派）→ **社区争议大**，生产更常用"锁做优化 + DB 约束兜底"

### 本项目落地
- 代码：`concurrence/lock/`（LocalDistributedLock 条纹锁 / RedisDistributedLock）
- 业务：期末结账 `PeriodApplicationService.close`，锁粒度 `period:close:2026-12`
- JUC 点：`ReentrantLock.tryLock(timeout)`、lock striping（按 key 映射锁，避免锁爆炸）
- **兜底原则**：结账还有"草稿凭证校验"这个业务守卫，锁只是防重复执行，不是正确性的唯一防线。信贷项目的额度扣减更是"分布式锁 + DB 乐观锁 @Version"双保险。

## 3. 缓存-数据库双写一致性

| 方案 | 不一致窗口 | 复杂度 | 说明 |
|---|---|---|---|
| 先更新 DB 再删缓存（Cache-Aside） | 小 | 低 | **默认首选**；删除失败靠重试/订阅 binlog |
| 先删缓存再更新 DB | 大 | 低 | 并发读会把旧值写回 ❌ |
| 延迟双删 | 很小 | 中 | 本项目采用：删→更→延迟再删 |
| 订阅 binlog 异步删（Canal） | 很小 | 高 | 与业务解耦，最彻底，生产主流 |
| 版本号/时间戳比对 | 极小 | 高 | 写缓存带版本，读校验 |

### 本项目落地
- 代码：`application/concurrence/DoubleDeleteExecutor`（多 key 版本支持一张凭证多科目）
- 业务：凭证过账后，涉及的科目余额缓存执行延迟双删（`VoucherPostingService.saveAndApply`）
- **诚实结论**：双写一致性没有银弹，只能把窗口缩到毫秒级并接受最终一致；要求强一致就别把这份数据放缓存（如可用额度扣减，走 DB 乐观锁）。

## 4. 缓存三大问题

| 问题 | 现象 | 解法 | 本项目代码 |
|---|---|---|---|
| **穿透**（查不存在的 key） | 恶意 key 绕过缓存打爆 DB | ① 布隆过滤器拦截；② 空值缓存短 TTL | `SimpleBloomFilter`（信贷项目黑名单实战）；余额查询占位 `EMPTY` |
| **击穿**（热点 key 过期瞬间） | 大量并发同时回源 | ① Singleflight/互斥重建；② 逻辑过期不删除 | `SingleflightLoader`（试算平衡表回源合并，测试证明 10 并发只回源 1 次） |
| **雪崩**（大批 key 同时过期/缓存宕机） | DB 瞬时洪峰 | ① TTL 随机抖动；② 多级缓存；③ 熔断降级限流 | `CacheTtls.withJitter`；缓存失效时查询侧直接回 DB（可再加限流保护） |

布隆过滤器参数推导：m = −n·ln(p)/(ln2)²，k = m/n·ln2；特性是"可能存在（有误判）、一定不存在（无误判）"，所以拦截语义只有"不在白名单/黑名单"这种单向场景可用。

## 5. 限流

| 算法 | 特点 | 缺点 | 本项目 |
|---|---|---|---|
| 固定窗口计数 | 简单 | 窗口边界 2 倍突刺 | — |
| 滑动窗口 | 平滑 | 内存与精度权衡 | `SlidingWindowRateLimiter`（位打包计数） |
| 漏桶 | 恒定速率整形 | 无法应对突发 | — |
| **令牌桶** | 允许突发、平均限速 | 实现稍复杂 | `TokenBucketRateLimiter`（CAS 惰性补充，无锁） |

- 落点：报表导出接口 429；银企直连配额保护（`MockBankGateway`）。
- 分布式限流：Redis + Lua 令牌桶（同 key 同桶）或网关层（Nginx/Sentinel 集群流控）。
- 测试技巧：时间源 `LongSupplier` 注入 → 拨快时钟确定性断言（见 TokenBucketRateLimiterTest）。

## 6. 熔断与降级

- 状态机：CLOSED（连续 N 次失败 → OPEN）→ OPEN（快速失败，冷却期）→ HALF_OPEN（放行 1 个探测）→ 成功 CLOSED / 失败 OPEN。
- 代码：`concurrence/breaker/CircuitBreaker`；落点：银企直连；接口层把 `BreakerOpenException` 翻译成 **503**。
- 降级策略示例：熔断期报销转"人工线下打款"队列，或提供"仅记账不付款"的降级开关。
- 生产替代：Resilience4j（滑动窗口统计 + 半开多探测 + 注解 `@CircuitBreaker(name=...)`）、Sentinel（控制台 + 集群流控）。

## 7. 其他大流量必备（本项目点到、面试常考）

- **幂等设计三件套**：应用层守卫（IdempotentGuard）+ DB 唯一索引（t_voucher.biz_doc_no UNIQUE）+ 业务状态机（凭证 DRAFT→POSTED 单向）。
- **批量与分页**：深分页用游标（where id > lastId）代替 limit 100000,10；大批量写用批量 insert。
- **读写分离与分库分表**：总账明细表按 period 分区/归档；分片键选择（sharding-key 要让热查询单分片完成）。
- **线程池**：异步任务独立线程池 + 有界队列 + 拒绝策略（CallerRuns/Abort），拒绝 Java 默认 Executors（无界队列 OOM）。
- **可观测性**：日志（traceId 贯穿）、指标（QPS/RT/熔断状态）、告警——生产比代码更重要。
