package com.example.erp.application.expense;

import com.example.erp.domain.expense.BudgetDomainService;
import com.example.erp.domain.expense.event.ExpenseApprovedEvent;
import com.example.erp.domain.expense.event.ExpenseReimbursedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 费控事件监听器：审批通过 → 预算占用；报销过账 → 预算消耗。
 * 占用失败（超预算）在同事务抛异常 → 审批动作整体回滚（强一致）。
 */
@Component
@RequiredArgsConstructor
public class ExpenseBudgetEventHandler {

    private final BudgetDomainService budgetDomainService;

    @EventListener
    @Transactional
    public void onApproved(ExpenseApprovedEvent event) {
        budgetDomainService.occupy(event.getOrgId(), event.getCategoryCode(),
                periodOf(), event.getRequestNo(), event.getAmount());
    }

    @EventListener
    @Transactional
    public void onReimbursed(ExpenseReimbursedEvent event) {
        budgetDomainService.consume(event.getOrgId(), event.getCategoryCode(),
                periodOf(), event.getRequestNo());
    }

    private String periodOf() {
        java.time.LocalDate today = java.time.LocalDate.now();
        return "%04d-%02d".formatted(today.getYear(), today.getMonthValue());
    }
}
