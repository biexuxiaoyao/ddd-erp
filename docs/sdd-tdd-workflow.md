# 开发流程：DDD 领域建模 → SDD 规格驱动 → TDD 测试驱动验收

> 以 ddd-erp 的真实功能「费用报销的预算占用」为例走一遍完整闭环。
> （信贷项目的对应示例是「等额本息还款计划生成」，见 ddd-credit/docs/sdd-tdd-workflow.md）

## 阶段一：DDD 领域建模（产出：模型 + 规则清单 + 事件清单）

事件风暴草图（费用报销）：

```
领域事件：  费用已提交 → 费用已批准 → 预算已占用 → 费用已报销 → 凭证已生成
命令：      提交申请 / 批准 / 驳回 / 报销
聚合：      ExpenseRequest(费用申请), Budget(预算)
业务规则：  BR-E1 只有待审批可批准；BR-E2 预算不足拒绝占用；
            BR-E3 同一申请重复审批只占用一次；BR-E4 报销将占用转为已使用
```

产出建模决策（为什么 Budget 是聚合、审批流不是引擎）见 README 建模决策表。

## 阶段二：SDD 规格驱动开发（产出：可执行规格 = 验收标准的唯一来源）

`US-EXP-001 费用报销预算占用`

| 编号 | 规格 |
|---|---|
| 接口契约 | `POST /api/expense/requests/{no}/approve`，body `{approver, opinion}`；成功 200；超预算 400 `BUDGET_EXCEED` |
| BR-E1 | 申请单状态必须为 SUBMITTED 才能批准，否则抛 `DomainException("只有待审批状态可以批准")` |
| BR-E2 | 批准后必须成功占用预算：`occupied + used + amount <= total`，违反则整笔审批**回滚**（事件同事务） |
| BR-E3 | 幂等：同一 requestNo 重复批准，预算只占用一次（聚合内 occupation 明细去重） |
| BR-E4 | 报销（reimburse）后 `occupied -= amount, used += amount`，可用额度不变 |
| AC-1 (Given/When/Then) | Given 预算 50000 且申请 3000 已提交 When 批准 Then 状态=APPROVED 且 occupied=3000 |
| AC-2 | Given 预算剩余 47000 且申请 50000 When 批准 Then 400 + 预算不变 + 申请仍为 SUBMITTED（回滚） |
| AC-3 | Given 申请 3000 已批准 When 再次批准 Then occupied 仍为 3000 |
| AC-4 | Given 已批准 When 报销 Then occupied=0, used=3000, available=47000 |

SDD 的关键动作：**把 BR/AC 写进代码评审清单与测试命名**，规格即验收。

## 阶段三：TDD 测试驱动验收（红 → 绿 → 重构）

测试与规格一一映射（测试名即规格名）：

| 规格 | 测试方法（真实存在于代码库） |
|---|---|
| BR-E1 | （由聚合状态机覆盖）`ExpenseRequest.approve` 内守卫 |
| BR-E2/AC-1 | `BudgetTest.审批占用预算` |
| BR-E2/AC-2 | `BudgetTest.超预算占用被拒绝` + 冒烟验证（批准返回 400 且可重试） |
| BR-E3/AC-3 | `BudgetTest.同一申请重复审批只占用一次_幂等` |
| BR-E4/AC-4 | `BudgetTest.报销消耗占用转已使用` / `驳回释放占用` |

验收测试（冒烟脚本）验证端到端：
`批准超预算申请(应400+回滚)` → 返回 `预算不足…可用¥47000.00，需占用¥50000.00`，申请仍可驳回/修改。

## 三个阶段的交付物清单

| 阶段 | 交付物 | 质量门 |
|---|---|---|
| DDD | 事件风暴图、聚合/规则/事件清单、上下文映射 | 规则都能落到聚合方法或规约上，无"Service 泥球" |
| SDD | US 规格（接口契约 + BR 编号 + AC Given/When/Then） | 每个 BR 有唯一编号，接口错误码可穷举 |
| TDD | 测试金字塔：领域单测（无框架）→ 组件单测 → 验收冒烟 | 测试名 = 规格名；红灯先行；覆盖率要求聚合行为 100% |

## 常见反模式

1. 先写代码后补测试（测试变成"确认既有行为"而非"驱动设计"）；
2. 规格文档与代码漂移（没有 BR 编号 → 无法建立映射）；
3. 集成测试代替领域单测（慢、难定位、掩盖贫血模型）；
4. mock 一切（聚合行为测试根本不需要 mock，参考 BudgetTest 全程无框架）。
