# ddd-erp · 业财一体化 ERP 教学案例

> 以 DDD 四层架构实现的业财一体化 ERP：**进销存**（采购/销售/库存）、**费控**（预算/申请/审批/报销）、**财务核心**（凭证/总账/期间），并内置一套**高并发组件库**（分布式锁、限流、熔断、缓存三大问题治理、幂等、本地消息表）。
>
> 技术栈：Java 17 · Spring Boot 3.5 · Spring AI 1.1 · JPA + H2 · 手写高并发组件（JUC 实战）· spring-kafka/redis 可切换适配
>
> 本项目与《ddd-credit 信贷管理系统》《ddd-ecommerce 电商平台》构成三域对照学习系列。

---

## 0. 这套 ERP 覆盖了什么

| 业务块 | 功能 | 上下文 |
|---|---|---|
| 进 | 采购订单（状态机/收货/超收守卫）→ 入库 | purchase / inventory |
| 销 | 销售订单（确认预留/发货/防超卖）→ 出库 + 应收凭证 | sales / inventory / finance |
| 存 | 库存聚合（在库/已分配/可用）、调拨（跨聚合原子）、盘点 | inventory |
| 费控 | 预算（占用/消耗/释放三阶段 + 幂等）、费用申请（状态机 + 审批记录）、报销打款（熔断/限流保护） | expense |
| 财务 | 凭证聚合（**借贷必平**不变量、过账不可变）、总账发生额、试算平衡表、会计期间结账 | finance |
| 业财一体化 | 业务事实 → 记账模板 → 凭证 → 总账，同一事务强一致；跨系统集成走**本地消息表** | 全部 |
| 高并发 | 见 [docs/high-concurrency-handbook.md](docs/high-concurrency-handbook.md) | infrastructure |

## 1. 建模决策表：不是所有场景都用 DDD（核心教学点）

| 业务场景 | 复杂度 | 选择 | 理由 |
|---|---|---|---|
| 凭证/总账 | ★★★★ | **DDD 聚合** | "借贷必平""过账不可变"是强不变量，聚合是唯一合适的封装 |
| 库存 | ★★★★ | **DDD 聚合** | 预留/可用量计算、防超卖、跨仓调拨原子性 |
| 预算 | ★★★★ | **DDD 聚合** | 占用/消耗/释放三阶段 + 幂等 + 超额拦截 |
| 采购/销售订单 | ★★★ | **DDD 聚合（中等）** | 状态机 + 行级守卫（不可超收/超发），但规则相对直观 |
| 费用申请 | ★★ | **轻聚合 + 事件** | 状态机为主，预算联动靠领域事件 |
| 审批流 | ★★ | **状态机 + 审批记录表** | 单级固定审批不值得引入流程引擎；多级会签/加签才考虑（Activiti/Camunda） |
| 物料/客户/供应商主数据 | ★ | **贫血实体 + 事务脚本** | 数据密集规则稀疏，强行建模只会得到"假聚合" |
| 试算平衡表/报表 | ★ | **CQRS 查询侧（纯读）** | 无业务行为，只有聚合计算；优化点是缓存而非模型 |

> 判断口诀：**规则多且会演化 → 聚合；数据多规则少 → 事务脚本；只有读 → 查询侧；跨系统 → 事件 + 消息表。**

## 2. 四层架构与模块

```
ddd-erp
├── ddd-erp-domain          领域层：聚合/实体/值对象/领域服务/领域事件/仓储接口（零框架）
├── ddd-erp-application     应用层：用例编排 + CQRS + 技术端口声明（锁/幂等/缓存/消息表端口）
├── ddd-erp-infrastructure  基础设施层：JPA、高并发组件实现、防腐层（银行网关）、Outbox 投递
├── ddd-erp-interfaces      接口层：REST + 异常翻译（限流→429，熔断→503，锁冲突→409）
└── ddd-erp-bootstrap       启动：装配 + 种子数据 + @EnableScheduling
```

依赖方向（依赖倒置）：`interfaces → application → domain ← infrastructure`。
**注意本项目的一个进阶设计**：分布式锁、幂等守卫、缓存存储、Outbox 这些"技术端口"声明在**应用层**（`application.concurrence` / `application.integration`），实现藏在基础设施层——应用层不 import 任何 infrastructure 类，这一层是最容易做错的地方（本项目重构过一次，git 历史式的教训写在类注释里）。

## 3. 业财一体化：核心链路（采购收货为例）

```mermaid
sequenceDiagram
    participant U as 仓库员
    participant PC as PurchaseController(接口层)
    participant PAS as PurchaseOrderApplicationService(应用层)
    participant PO as PurchaseOrder聚合
    participant IH as PurchaseInventoryHandler(库存侧监听)
    participant VH as VoucherPostingService(凭证过账枢纽)
    participant L as LedgerService(总账领域服务)
    participant O as Outbox本地消息表

    U->>PC: POST /receive 收货
    PC->>PAS: receive(orderNo, cmd)
    PAS->>PO: receive(receiptNo, materialId, qty)
    Note over PO: 守卫不可超收/状态流转/注册收货事件
    PAS->>PAS: save + publishAll(pullDomainEvents)
    PAS->>IH: PurchaseReceivedEvent(同事务)
    IH->>IH: Inventory.receive() 入库
    PAS->>VH: PurchaseReceivedEvent → postPurchaseReceipt
    Note over VH: 幂等守卫(receiptNo) + 期间守卫 + 延迟双删
    VH->>VH: VoucherFactory.create(借贷必平) → post
    VH->>L: LedgerService.apply 凭证→总账发生额
    VH->>O: append(erp.finance.voucher.posted) 同一事务
    O->>O: OutboxRelay 定时投递(重试/退避/DEAD)
    VH-->>PC: voucherNo
    PC-->>U: 收货凭证 V-1（借:库存商品+进项税 贷:应付账款）
```

**凭证记账模板**（可扩展为记账规则引擎）：

| 业务事件 | 借方 | 贷方 |
|---|---|---|
| 采购收货 | 库存商品(净额)、应交税费-进项税额 | 应付账款(价税合计，辅助核算=供应商) |
| 销售发货 | 应收账款(价税合计，辅助核算=客户) | 主营业务收入(净额)、应交税费-销项税额 |
| 费用报销 | 管理费用 | 其他应付款-员工(辅助核算=申请人) |

## 4. 高并发组件总览（全部手写、带单元测试）

| 组件 | 位置 | 业务落点 | 对应知识点 |
|---|---|---|---|
| 分布式锁（条纹锁/Redis SETNX+Lua） | `concurrence/lock` | 期末结账 `PeriodApplicationService` | JUC ReentrantLock、lock striping、Lua 原子释放、看门狗 |
| 令牌桶限流（CAS 惰性补充） | `concurrence/ratelimit` | 报表导出接口、银企直连配额 | CAS、AtomicReference、注入时钟测试 |
| 滑动窗口限流（分桶打包计数） | `concurrence/ratelimit` | 同上（两种算法可对比） | 位打包、懒清理 |
| 熔断器（CLOSED→OPEN→HALF_OPEN） | `concurrence/breaker` | 银企直连 `MockBankGateway` | 状态机、注入 Clock 测试、快速失败 |
| 布隆过滤器 | `concurrence`（应用层） | （信贷项目的黑名单是主战场） | BitSet、误判率推导 |
| Singleflight 请求合并 | `concurrence`（应用层） | 试算平衡表回源 | CompletableFuture、putIfAbsent 抢占 |
| 延迟双删 | `concurrence/cache` | 凭证过账后科目余额缓存 | 缓存-DB 双写一致性 |
| TTL 抖动 | `concurrence`（应用层） | 余额缓存过期打散 | 缓存雪崩 |
| 幂等守卫 | `concurrence/idempotent` | 收货/发货/报销凭证生成 | 幂等三件套：应用层守卫 + 唯一索引兜底 + 业务状态机 |
| 本地消息表 Outbox | `outbox` | 凭证过账/期间结账集成事件 | 最终一致、指数退避、DEAD 兜底、消费幂等 |

> 详解与生产对照（Redisson / Resilience4j / Sentinel / Canal）见 `docs/high-concurrency-handbook.md`。

## 5. 快速开始

```bash
mvn clean test          # 90 个测试（领域 40 + 应用 12 + 基础设施 35 + 启动 3）
mvn spring-boot:run -pl ddd-erp-bootstrap
```

演示流程（端口 8081，H2 控制台 `/h2-console`）：

```bash
# 1. 采购收货 → 业财联动
curl -s -X POST localhost:8081/api/purchase-orders -H 'Content-Type: application/json' \
  -d '{"supplierId":"S1","warehouseId":"WH01","items":[{"materialId":"M1","quantity":10,"price":"4000","taxRate":0.13}]}'
# → PO-1
curl -s -X POST localhost:8081/api/purchase-orders/PO-1/submit
curl -s -X POST localhost:8081/api/purchase-orders/PO-1/receive -H 'Content-Type: application/json' \
  -d '{"materialId":"M1","quantity":10}'
# → RC-xxx；此时：库存 onHand=110；凭证已过账（借 40000+5200 = 贷 45200）；outbox 产出 SENT 消息

curl -s "localhost:8081/api/finance/vouchers/by-biz-doc/<RC号>"      # 查凭证
curl -s "localhost:8081/api/finance/trial-balance?period=2026-12"    # 试算平衡表
curl -s "localhost:8081/api/finance/outbox"                          # 本地消息表观测

# 2. 费控：申请→批准(预算占用)→报销(银行打款熔断保护+凭证)
curl -s -X POST localhost:8081/api/expense/requests -H 'Content-Type: application/json' \
  -d '{"orgId":"ORG01","applicant":"张三","categoryCode":"TRAVEL","amount":"3000","reason":"出差"}'
# → EXP-1 → /submit → /approve → /reimburse；期间可观察 /api/expense/budgets

# 3. 限流演示：快速连点导出接口，第 11 次左右返回 429
curl -s "localhost:8081/api/finance/export/trial-balance?period=2026-12"

# 4. 熔断演示：application.yml 设 erp.demo.bank.fail=true 重启，连续报销 3 次触发熔断 → 503

# 5. 期末结账（分布式锁 + 草稿凭证校验）
curl -s -X POST localhost:8081/api/finance/periods/2026-12/close
```

## 6. 开发流程：DDD → SDD → TDD

三阶段如何在本项目落地（以"费用报销预算占用"为例），见 [docs/sdd-tdd-workflow.md](docs/sdd-tdd-workflow.md)。

## 7. 中间件选型

Kafka vs RocketMQ 的完整对比与本项目接入方式，见 [docs/kafka-vs-rocketmq.md](docs/kafka-vs-rocketmq.md)。

## 8. 高并发常见问题手册

分布式事务 / 分布式锁 / 缓存-数据库双写一致性 / 缓存三大问题 / 限流熔断，见 [docs/high-concurrency-handbook.md](docs/high-concurrency-handbook.md)。

## 9. AI 接入：Spring AI 场景

两个场景，完整走通"需求分析 → DDD → SDD → TDD"，文档见 [`docs/ai/`](docs/ai/README.md)。

| 场景 | 类型 | AI 做什么 | 人做什么 | 关键护栏 |
|---|---|---|---|---|
| 费用报销预审 | 写路径（advisory） | 给出风险提示与证据 | 财务采纳/忽略，审批仍走原流程 | code 白名单、evidence 必填、风险等级由 findings 计算、置信度阈值 |
| 凭证摘要建议 | 读路径 | 生成摘要候选 | 会计采用或改写 | 禁数字/金额/日期/借贷字样、低置信度提示复核 |

**架构**：AI 端口在应用层，Spring AI 只是适配器；预审聚合刻意没有"批准报销"方法，报销状态机保持不变。

```bash
# 默认 Mock，无需 API Key（端口 8081）
mvn spring-boot:run -pl ddd-erp-bootstrap

curl -X POST localhost:8081/api/ai/expenses/EXP-1/pre-reviews
curl -X POST localhost:8081/api/ai/voucher-memos/suggestions \
  -H 'Content-Type: application/json' \
  -d '{"businessType":"采购入库","accountNames":["原材料","应付账款"],"summaryHint":"采购入库成本结转"}'
```

切换真实模型：`export SPRING_AI_OPENAI_API_KEY=... AI_PROVIDER=spring-ai`；兼容 OpenAI 协议的网关通过 `SPRING_AI_OPENAI_BASE_URL` 指定。未配置 Key 时启动即失败（fail fast）。

**面试可讲**：AI 不碰记账规则、风险等级不信任模型自评、证据链、读路径不需要聚合、启动装配也有测试。
**本地真实验证**：已用本机 Ollama（qwen2.5:0.5b）与 Docker PostgreSQL 跑通真实链路，
记录见 [docs/ai/04-local-verification.md](docs/ai/04-local-verification.md)。
PostgreSQL 为可选 profile：`SPRING_PROFILES_ACTIVE=postgres POSTGRES_PASSWORD=...`。


## 10. 验证记录

- ✅ 90/90 测试通过（原 35：领域 18 + 并发组件 17；新增 55：领域 22 + 应用 12 + 基础设施 18 + 启动 3）
- ✅ 冒烟：采购收货 → 库存 110 + 凭证 V-1（借贷平衡）+ 试算平衡表正确 + Outbox SENT
- ✅ 费控：预算占用 3000 → 报销消耗 → 超预算申请批准被拒（400 回滚）
- ✅ 期末结账成功；关闭期间后入账被拦截
