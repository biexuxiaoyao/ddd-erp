package com.example.erp.application.expense.dto;

import com.example.erp.domain.expense.Budget;

/** 预算查询结果。 */
public record BudgetDTO(String orgId, String categoryCode, String period,
                        String totalAmount, String occupied, String used, String available) {

    public static BudgetDTO from(Budget budget) {
        return new BudgetDTO(budget.getOrgId(), budget.getCategoryCode(), budget.getPeriod(),
                budget.getTotalAmount().toString(), budget.getOccupied().toString(),
                budget.getUsed().toString(), budget.available().toString());
    }
}
