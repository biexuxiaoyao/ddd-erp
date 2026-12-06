# AI 接入总览（ddd-erp）

本目录记录 ERP 项目两个 AI 场景的落地：**需求分析 → DDD → SDD → TDD**。
ERP 的核心矛盾是"业财一体化的确定性"与"模型的非确定性"——AI 必须被挡在记账规则之外。

## 1. 两个场景

| 编号 | 场景 | 类型 | AI 的角色 | 人的角色 |
|---|---|---|---|---|
| S1 | 费用报销 AI 预审 | 写路径（advisory） | 给出风险提示与证据 | 财务决定采纳/忽略，审批仍走原流程 |
| S2 | 凭证摘要建议 | 读路径 | 生成摘要候选 | 会计采用或改写，AI 不写库 |

## 2. 架构

```
Controller → ApplicationService → Port ← SpringAiAdapter / MockAdapter
                    ↓
              Domain（聚合/规约/事件）← 零 AI 依赖
```

- 预审报告是独立聚合：AI 只改预审状态，**不改报销单状态**；
- 风险等级由 findings 计算，**不采用模型自评**；
- 凭证摘要只返回建议，不落库、不生成凭证；
- 默认 `mock`，无需 Key、无网络可跑通全部测试；`spring-ai` 模式手动构建 `ChatClient`。

## 3. 快速体验

```bash
# 默认 mock，端口 8081
mvn spring-boot:run -pl ddd-erp-bootstrap

# 创建报销单
curl -s -X POST localhost:8081/api/expense/requests -H 'Content-Type: application/json' \
  -d '{"orgId":"ORG-1","applicant":"u001","categoryCode":"TRAVEL","amount":"1200.00","reason":"客户拜访差旅"}'

# 生成预审
curl -s -X POST localhost:8081/api/ai/expenses/EXP-1/pre-reviews
# => {"code":0,...,"data":"PR-xxxxxxxx"}

curl -s localhost:8081/api/ai/pre-reviews/PR-xxxxxxxx

curl -s -X POST localhost:8081/api/ai/pre-reviews/PR-xxxxxxxx/accept \
  -H 'Content-Type: application/json' -d '{"reviewer":"alice","comment":"已核对发票"}'

# 凭证摘要建议
curl -s -X POST localhost:8081/api/ai/voucher-memos/suggestions -H 'Content-Type: application/json' \
  -d '{"businessType":"采购入库","accountNames":["原材料","应付账款"],"summaryHint":"采购入库成本结转"}'
```

## 4. 切换真实模型

```bash
export SPRING_AI_OPENAI_API_KEY=sk-...
export AI_PROVIDER=spring-ai
# 可选：AI_MODEL、SPRING_AI_OPENAI_BASE_URL（OpenAI 兼容网关）
mvn spring-boot:run -pl ddd-erp-bootstrap
```

`provider=spring-ai` 但 Key 为空时启动失败并提示原因（fail fast）。

## 5. 文档导航

| 文档 | 内容 |
|---|---|
| [01-requirements.md](01-requirements.md) | 需求分析 |
| [02-ddd-sdd.md](02-ddd-sdd.md) | DDD 模型、SDD 规格、API、Prompt、护栏 |
| [04-local-verification.md](04-local-verification.md) | 本地 Ollama + PostgreSQL 真实验证记录 |
| [03-tdd.md](03-tdd.md) | 测试设计与验证记录 |

## 6. 面试可讲的五个点

1. **AI 不碰记账规则**：预审只是提示，凭证/预算/库存的确定性逻辑不经过模型；
2. **风险等级不信任模型自评**：由 findings 的最高 severity 计算；
3. **证据链**：每条 finding 必须有 evidence，便于财务复核；
4. **读路径不造聚合**：摘要建议没有状态变化，就不需要仓储与事务；
5. **可测试性**：55 个新增测试全部离线，覆盖装配、异常映射与 Mock 输出护栏。
