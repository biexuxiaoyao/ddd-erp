# 04 · 本地真实环境验证（Ollama + PostgreSQL）

> 验证 Real Path：真实模型调用、真实数据库、真实 HTTP 链路。结论：**装配与护栏正确，0.5B 模型质量不足。**

## 1. 环境

| 组件 | 配置 |
|---|---|
| Ollama | `qwen2.5:0.5b` |
| API | OpenAI 兼容 `http://localhost:11434`，Key 任意 |
| 数据库 | Docker `postgres:16-alpine`，库 `ddd_erp` |
| 应用 | Spring Boot 3.5.16 + Spring AI 1.1.8，JDK 25 |

```bash
export AI_PROVIDER=spring-ai AI_MODEL=qwen2.5:0.5b
export SPRING_AI_OPENAI_BASE_URL=http://localhost:11434
export SPRING_AI_OPENAI_API_KEY=ollama
export SPRING_PROFILES_ACTIVE=postgres POSTGRES_PASSWORD='***'
mvn spring-boot:run -pl ddd-erp-bootstrap
```

## 2. 数据库验证

- `application-postgres.yml` 启用 PostgreSQL；创建 `EXP-1` 后 `t_expense_request` 可查到 `EXP-1|DRAFT`；
- 默认 H2 配置不变，Postgres 是可选 profile。

## 3. 场景验证结果

### S1 费用报销预审（真实模型）

- `POST /api/ai/expenses/EXP-1/pre-reviews` → `PR-*`，状态 GENERATED；
- 输出：`MISSING_INVOICE`(MEDIUM)、`DUPLICATE_CLAIM`(LOW)，`overallRisk=MEDIUM`（由 findings 计算，未采用模型自评）；
- **质量问题**：
  - 证据出现"其他客户存在预算超支"这类与单据无关的描述（疑似编造）；
  - 模型置信度给到 `1.0`，明显过度自信；
- **关键验证**：采纳预审后查询报销单，状态仍为 `DRAFT`——AI 没有审批权，结构上无法越权。

### S2 凭证摘要建议（真实模型）

- 输出「采购入库后，根据成本调整确认原材料并结转至应付账款。」，置信度 0.98；
- 通过 8~50 字、无金额/日期/借贷字样等规则；
- 说明：摘要类场景对 0.5B 相对友好，但仍需人工确认科目与金额一致性。

## 4. 结论

| 验证项 | 结果 |
|---|---|
| Spring AI → Ollama 链路 | ✅ |
| JSON 输出模式 | ✅ |
| findings 白名单/证据校验 | ✅ 拦截非法输出 |
| overallRisk 由规则计算 | ✅ 与模型自评无关 |
| 报销状态不被 AI 修改 | ✅ |
| PostgreSQL 持久化 | ✅ |
| 0.5B 证据质量/置信度 | ⚠️ 不可用于生产 |

> 面试可讲：预审报告是"建议"不是"审批"；把风险等级计算放在领域层，模型只负责找线索，避免"模型说高风险就高风险"。
