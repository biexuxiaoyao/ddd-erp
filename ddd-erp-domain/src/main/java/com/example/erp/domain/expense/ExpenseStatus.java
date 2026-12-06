package com.example.erp.domain.expense;

/** 费用申请状态机：草稿 → 已提交 → 已批准/已驳回 → 已报销。 */
public enum ExpenseStatus {

    DRAFT("草稿"),
    SUBMITTED("待审批"),
    APPROVED("已批准"),
    REJECTED("已驳回"),
    REIMBURSED("已报销");

    private final String description;

    ExpenseStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
