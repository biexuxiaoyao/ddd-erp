# 02 · DDD 建模与 SDD 规格（ddd-erp）

## 1. 上下文与边界

| 上下文 | 职责 | AI 场景的位置 |
|---|---|---|
| expense（费控） | 报销单状态机、预算占用 | AI 预审只读取报销单，不修改状态 |
| finance（财务） | 凭证、总账、期间 | 摘要建议不写库、不生成凭证 |
| **expense.preview（新增支撑子域）** | 预审报告生命周期 | 只做"提示"，不做审批 |
| **finance.memo（新增支撑子域）** | 摘要候选与合规校验 | 只读建议，无聚合 |

## 2. 领域模型

### 2.1 预审聚合 `ExpensePreReview`

| 字段 | 说明 |
|---|---|
| preReviewId | `PR-xxxxxxxx` |
| expenseId | 报销单编号 |
| findings | 最多 5 条，code 白名单，evidence 必填 |
| overallRisk | LOW / MEDIUM / HIGH，**由 findings 最高等级计算** |
| confidence | 0~1，<0.6 拒绝生成 |
| status | GENERATED / ACCEPTED / DISMISSED |
| reviewer / comment | 人工动作留痕 |

**不变量**

1. findings 非空、≤5 条、code 白名单、evidence 非空；
2. overallRisk 不接受外部传入，由聚合计算；
3. accept/dismiss 仅 GENERATED 可流转，reviewer 必填；
4. **没有** approveExpense / reimburse 等方法——审批权不在预审聚合。

### 2.2 摘要建议 `VoucherMemoSuggestion`

值对象：`text`、`confidence`、`warnings`。
`VoucherMemoPolicy` 校验 8~50 字、禁数字/金额、禁日期、禁"借/贷"，低置信度追加人工复核提示。无聚合、无仓储。

### 2.3 事件

- `PreReviewGeneratedEvent` / `PreReviewAcceptedEvent`：审计、财务工作台、模型质量看板。

### 2.4 端口与适配器

| 端口 | 实现 | 输出 |
|---|---|---|
| `ExpensePreReviewer` | Spring AI / Mock | findings、confidence |
| `VoucherMemoAdvisor` | Spring AI / Mock | text、confidence |

## 3. 关键决策

| 决策 | 理由 |
|---|---|
| 预审独立聚合 | 预审有自己的状态与审计需求，且不能触碰报销状态机 |
| overallRisk 由 findings 计算 | 模型自评等级不可靠，规则计算可测试 |
| 模型输出用 `PreReviewFindingData` 承接 | 原始数据故意不校验，由 Policy 统一裁决，形成"422 格式 / 400 业务"分层 |
| 摘要建议不建聚合 | 无状态变化，建聚合只会制造假复杂度 |
| 手动构建 ChatClient | 避免 Starter 在无 Key 时装配无关模型导致启动失败 |

## 4. SDD：用户故事与验收标准

### US-ERP-AI-01 生成预审报告

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | 报销单存在，模型输出合规 | 生成 | 返回 `PR-*`，状态 GENERATED，发事件 |
| AC2 | findings 含白名单外 code | 生成 | 400，不落库 |
| AC3 | 某条 finding 无 evidence | 生成 | 400 |
| AC4 | findings 超过 5 条 | 生成 | 400 |
| AC5 | 置信度 < 0.6 | 生成 | 422，不落库 |
| AC6 | 模型返回非 JSON | 生成 | 422 |

### US-ERP-AI-02 采纳/忽略预审

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | GENERATED | accept(alice, comment) | ACCEPTED，记录 reviewer/comment |
| AC2 | GENERATED | dismiss(alice, reason) | DISMISSED，记录原因 |
| AC3 | 已处理 | 再次 accept | 400 |
| AC4 | reviewer 为空 | accept | 400 |
| AC5 | ACCEPTED | 查询报销单 | 报销单状态不变（仍 DRAFT） |

### US-ERP-AI-03 凭证摘要建议

| AC | Given | When | Then |
|---|---|---|---|
| AC1 | 正常输入 | 请求建议 | 返回 8~50 字摘要与置信度 |
| AC2 | 摘要含金额/数字 | 请求建议 | 400 |
| AC3 | 摘要含日期 | 请求建议 | 400 |
| AC4 | 摘要含"借/贷" | 请求建议 | 400 |
| AC5 | 置信度 < 0.65 | 请求建议 | warnings 追加"建议人工复核" |

## 5. API 契约

| 方法 | 路径 | 请求 | 响应 |
|---|---|---|---|
| POST | `/api/ai/expenses/{expenseId}/pre-reviews` | — | `data: preReviewId` |
| GET | `/api/ai/pre-reviews/{preReviewId}` | — | DTO |
| POST | `/api/ai/pre-reviews/{preReviewId}/accept` | `{reviewer, comment}` | `data: null` |
| POST | `/api/ai/pre-reviews/{preReviewId}/dismiss` | `{reviewer, reason}` | `data: null` |
| POST | `/api/ai/voucher-memos/suggestions` | `{businessType, accountNames, summaryHint}` | 建议 DTO |

## 6. Prompt 规范

### 预审

```text
输入：报销单号、申请人、部门、科目、金额、事由、附件情况
输出 JSON：
{"findings":[{"code":"MISSING_INVOICE|OVER_BUDGET|POLICY_VIOLATION|DUPLICATE_CLAIM|UNUSUAL_TIME",
              "severity":"LOW|MEDIUM|HIGH","message":string,"evidence":string}],
 "confidence": 0~1}
约束：最多 5 条；不得编造发票号；不得给出"批准/驳回"结论；只输出 JSON。
```

### 摘要

```text
输入：业务类型、科目名称、摘要提示
输出 JSON：{"text": string, "confidence": 0~1}
约束：8~50 字；不含数字/金额/日期；不含"借/贷"；只输出 JSON。
```

## 7. 失败处理矩阵

| 场景 | 异常 | HTTP | 落库 |
|---|---|---|---|
| 模型网络/鉴权失败 | AiUnavailableException | 503 | 否 |
| 非 JSON/字段缺失/置信度越界 | AiOutputInvalidException | 422 | 否 |
| code 白名单/evidence/条数违规 | DomainException | 400 | 否 |
| 状态机非法流转 | DomainException | 400 | 否 |

## 8. 非功能要求

- 模型超时 ≤ 10s；仅对 503/超时重试；
- 预审与报销状态解耦：AI 失败不影响报销提交/审批/报销；
- 全链路留痕：model、confidence、reviewer、comment/reason；
- `provider=spring-ai` 无 Key 时启动失败（fail fast）。
