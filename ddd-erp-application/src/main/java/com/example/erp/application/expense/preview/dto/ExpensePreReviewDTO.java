package com.example.erp.application.expense.preview.dto;

import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.PreReviewFinding;
import com.example.erp.domain.expense.preview.RiskSeverity;

import java.time.Instant;
import java.util.List;

/** 预审报告查询结果（财务工作台）。 */
public record ExpensePreReviewDTO(String preReviewId, String expenseId,
                                  String overallRisk, String overallRiskDesc,
                                  List<FindingDTO> findings, String model, double confidence,
                                  String status, String statusDesc, String reviewer,
                                  String comment, Instant createdAt) {

    /** 单条风险结论。 */
    public record FindingDTO(String code, String severity, String severityDesc,
                             String message, String evidence) {

        static FindingDTO from(PreReviewFinding finding) {
            return new FindingDTO(finding.code(), finding.severity().name(),
                    finding.severity().getDescription(), finding.message(), finding.evidence());
        }
    }

    public static ExpensePreReviewDTO from(ExpensePreReview preReview) {
        RiskSeverity risk = preReview.getOverallRisk();
        return new ExpensePreReviewDTO(
                preReview.getId().value(),
                preReview.getExpenseId(),
                risk.name(),
                risk.getDescription(),
                preReview.getFindings().stream().map(FindingDTO::from).toList(),
                preReview.getModel(),
                preReview.getConfidence(),
                preReview.getStatus().name(),
                preReview.getStatus().getDescription(),
                preReview.getReviewer(),
                preReview.getComment(),
                preReview.getCreatedAt());
    }
}
