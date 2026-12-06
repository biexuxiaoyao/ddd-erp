package com.example.erp.application.expense.preview;

import com.example.erp.domain.expense.preview.PreReviewFindingData;

import java.util.List;

/**
 * AI 生成的原始预审结果（应用层契约）。
 *
 * 注意：findings 还是 {@link PreReviewFindingData}（未校验的模型输出），
 * 必须经过领域护栏 {@code ExpensePreReviewPolicy} 才能进入聚合。
 * 这个"契约 → 校验 → 聚合"的三段式，是 AI 接入最常见的落地边界。
 */
public record GeneratedPreReview(List<PreReviewFindingData> findings, String model, double confidence) {

    public GeneratedPreReview {
        findings = findings == null ? List.of() : List.copyOf(findings);
    }
}
