package com.example.erp.application.expense;

/** 创建费用申请命令。 */
public record CreateExpenseCommand(String orgId, String applicant, String categoryCode,
                                   String amount, String reason) {
}
