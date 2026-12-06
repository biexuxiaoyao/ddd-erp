package com.example.erp.domain.expense.preview.event;

import com.example.erp.domain.expense.preview.RiskSeverity;
import com.example.erp.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

/**
 * 预审报告已生成事件：供财务工作台提醒、AI 质量看板、审计订阅。
 * 事件里携带【领域计算后的】overallRisk 与条目数，而不是模型自评值。
 */
@Getter
public class PreReviewGeneratedEvent extends AbstractDomainEvent {

    private final String preReviewId;
    private final String expenseId;
    private final RiskSeverity overallRisk;
    private final int findingCount;
    private final String model;
    private final double confidence;

    public PreReviewGeneratedEvent(String preReviewId, String expenseId, RiskSeverity overallRisk,
                                   int findingCount, String model, double confidence) {
        this.preReviewId = preReviewId;
        this.expenseId = expenseId;
        this.overallRisk = overallRisk;
        this.findingCount = findingCount;
        this.model = model;
        this.confidence = confidence;
    }
}
