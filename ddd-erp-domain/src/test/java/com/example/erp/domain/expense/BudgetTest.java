package com.example.erp.domain.expense;

import com.example.erp.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 预算聚合测试：占用/消耗/释放三阶段与幂等。 */
class BudgetTest {

    private Budget budget() {
        return new Budget("ORG01", "TRAVEL", "2026-12", Money.ofYuan("50000"));
    }

    @Test
    void 审批占用预算() {
        Budget budget = budget();
        budget.occupy("EXP-1", Money.ofYuan("3000"));
        assertEquals(Money.ofYuan("3000"), budget.getOccupied());
        assertEquals(Money.ofYuan("47000"), budget.available());
    }

    @Test
    void 超预算占用被拒绝() {
        Budget budget = budget();
        assertThrows(BudgetExceededException.class, () -> budget.occupy("EXP-1", Money.ofYuan("50001")));
    }

    @Test
    void 同一申请重复审批只占用一次_幂等() {
        Budget budget = budget();
        budget.occupy("EXP-1", Money.ofYuan("3000"));
        budget.occupy("EXP-1", Money.ofYuan("3000"));
        assertEquals(Money.ofYuan("3000"), budget.getOccupied());
    }

    @Test
    void 报销消耗占用转已使用() {
        Budget budget = budget();
        budget.occupy("EXP-1", Money.ofYuan("3000"));
        budget.consume("EXP-1");
        assertEquals(Money.zero(), budget.getOccupied());
        assertEquals(Money.ofYuan("3000"), budget.getUsed());
        assertEquals(Money.ofYuan("47000"), budget.available());
    }

    @Test
    void 驳回释放占用() {
        Budget budget = budget();
        budget.occupy("EXP-1", Money.ofYuan("3000"));
        budget.release("EXP-1");
        assertEquals(Money.zero(), budget.getOccupied());
        assertEquals(Money.ofYuan("50000"), budget.available());
    }
}
