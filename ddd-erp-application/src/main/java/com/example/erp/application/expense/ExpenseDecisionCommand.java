package com.example.erp.application.expense;

/** 审批决定命令（批准/驳回共用）。 */
public record ExpenseDecisionCommand(String approver, String opinion) {
}
