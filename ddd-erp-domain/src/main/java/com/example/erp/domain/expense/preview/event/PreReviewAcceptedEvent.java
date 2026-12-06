package com.example.erp.domain.expense.preview.event;

import com.example.erp.domain.expense.preview.RiskSeverity;
import com.example.erp.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/**
 * 财务采纳了预审建议（不等于批准报销）。
 * 该事件用于统计 AI 采纳率、反哺提示词，不改变任何报销单状态。
 */
@Getter
public class PreReviewAcceptedEvent extends AbstractDomainEvent {

    private final String preReviewId;
    private final String expenseId;
    private final String reviewer;
    private final RiskSeverity overallRisk;

    public PreReviewAcceptedEvent(String preReviewId, String expenseId, String reviewer,
                                  RiskSeverity overallRisk) {
        this.preReviewId = preReviewId;
        this.expenseId = expenseId;
        this.reviewer = reviewer;
        this.overallRisk = overallRisk;
    }
}
