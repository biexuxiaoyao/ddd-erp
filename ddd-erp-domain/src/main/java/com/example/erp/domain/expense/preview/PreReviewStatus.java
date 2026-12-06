package com.example.erp.domain.expense.preview;

/**
 * 预审报告状态机：GENERATED → ACCEPTED / DISMISSED（单向）。
 *
 * 注意这里【没有】"已批准报销"这个状态：
 * AI 预审只是财务的决策辅助，报销审批仍走 ExpenseRequest 原有的人工流程，
 * 两个状态机刻意不合并（见 ExpensePreReview 类注释）。
 */
public enum PreReviewStatus {

    GENERATED("已生成"),
    ACCEPTED("已采纳"),
    DISMISSED("已忽略");

    private final String description;

    PreReviewStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
