# 03 · TDD：测试设计与验证记录（ddd-erp）

## 1. 策略

| 层次 | 对象 | 手段 | 联网 |
|---|---|---|---|
| 领域 | 聚合、规约、值对象 | 纯 JUnit 5 | 否 |
| 应用 | 用例编排、失败不落库 | Fake 端口/仓储 + 事件记录器 | 否 |
| 基础设施 | JSON 解析、Mock 输出、装配选择 | 直接 new + 断言 | 否 |
| 启动 | Spring 上下文、异常映射 | `@SpringBootTest` + MockMvc | 否 |

## 2. 测试清单（新增 55 个）

### 领域（22 个）

| 测试类 | 覆盖 |
|---|---|
| `ExpensePreReviewTest` | findings 白名单/证据/条数；overallRisk 由最高 severity 计算；accept/dismiss 状态机；reviewer 必填 |
| `ExpensePreReviewPolicyTest` | 未知 code、evidence 为空、severity 为空 |
| `VoucherMemoPolicyTest` | 长度、金额/数字、日期、借/贷字样、低置信度 warning |

### 应用（12 个）

| 测试类 | 覆盖 |
|---|---|
| `ExpensePreReviewApplicationServiceTest` | 生成成功发事件；违规不落库；低置信度拒绝；accept/dismiss；重复处理拒绝；报销单不存在 |
| `VoucherMemoAssistServiceTest` | 正常建议；低置信度追加复核；空输入 |

### 基础设施（18 个）

| 测试类 | 覆盖 |
|---|---|
| `ExpensePreReviewPayloadParserTest` | 围栏 JSON、非法 JSON、未知 code、置信度越界 |
| `VoucherMemoPayloadParserTest` | 围栏 JSON、缺字段、非法 JSON |
| `MockAiAdaptersTest` | Mock 输出必须通过领域护栏 |
| `AiConfigurationTest` | mock/spring-ai 选择、缺 Key fail fast、无 ChatClient 降级 |

### 启动与接口（3 个）

| 测试类 | 覆盖 |
|---|---|
| `AiWiringTest` | Spring 上下文能装配两个 AI 场景 |
| `AiExceptionMappingTest` | 503/422 映射正确 |

## 3. 红 → 绿 → 重构

以预审为例：

1. **红**：先写"overallRisk 必须是 findings 的最高等级"——聚合还不存在；
2. **绿**：实现 `ExpensePreReview.generate`，内部计算 overallRisk；
3. **红**：补"evidence 为空必须拒绝"——发现只校验了 code；
4. **绿**：在 Policy 中加 evidence 校验，聚合工厂再兜底；
5. **红**：补"accept 后报销单仍为 DRAFT"——需要验证 AI 没有越权；
6. **绿**：应用服务只保存预审报告，不触碰 ExpenseRequest；
7. **重构**：把模型原始输出（PreReviewFindingData）与领域值对象（PreReviewFinding）分离。

## 4. 需求 → 测试映射

| 验收标准 | 测试 |
|---|---|
| overallRisk 由 findings 计算 | `overallRisk 取 findings 最高等级` |
| 证据链 | `evidence 为空被拒绝` |
| 不越权 | `accept 不改变报销单状态` |
| 摘要禁金额/日期/借贷 | `VoucherMemoPolicyTest` 对应用例 |
| 装配与 fail fast | `AiConfigurationTest`、`AiWiringTest` |

## 5. 运行

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home \
mvn -B -Dmaven.repo.local=/path/to/maven-repo clean test
```

## 6. 验证结果

| 模块 | 测试数 | 结果 |
|---|---:|---|
| domain | 40（原 18 + 新增 22） | 全绿 |
| application | 12（新增） | 全绿 |
| infrastructure | 35（原 17 + 新增 18） | 全绿 |
| bootstrap | 3（新增） | 全绿 |
| **合计** | **90** | **BUILD SUCCESS** |

冒烟验证（默认 mock，端口 18081）：

- 创建报销单 `EXP-1` → 生成预审 `PR-*`，findings 为 `MISSING_INVOICE`(MEDIUM) + `UNUSUAL_TIME`(LOW)，overallRisk=MEDIUM（计算得出）；
- accept 后预审 ACCEPTED、reviewer/comment 落库；查询报销单仍为 DRAFT（AI 无审批权）；
- 摘要建议返回"采购入库成本结转"，置信度 0.88；
- 不存在报销单 → 400；
- `provider=spring-ai` 且无 Key → 启动失败并提示 `app.ai.api-key`（fail fast）。

## 7. 未覆盖与后续

- 真实模型网络调用未验证（无 Key）；适配器由 Mock 与配置测试覆盖；
- 并发 accept/dismiss：内存仓储无锁，生产需 JPA 乐观锁；
- 预审 findings 与规则引擎（预算/发票）尚未融合，当前是模型独立输出；
- 摘要建议未与具体凭证绑定，后续可在 `Voucher` 上增加"采纳建议"命令。
