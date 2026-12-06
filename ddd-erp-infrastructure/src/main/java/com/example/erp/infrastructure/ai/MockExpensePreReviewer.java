package com.example.erp.infrastructure.ai;

import com.example.erp.application.expense.preview.ExpensePreReviewer;
import com.example.erp.application.expense.preview.GeneratedPreReview;
import com.example.erp.application.expense.preview.PreReviewRequest;
import com.example.erp.domain.expense.preview.PreReviewFindingData;

import java.util.List;

/**
 * 确定性费用预审器：默认启用，无需 API Key、无网络、可重复。
 *
 * 它的存在不是为了"假装有 AI"，而是让整个应用（含演示与测试）
 * 在没有外部依赖时也能跑通完整业务闭环（生成 → 采纳/忽略 → 查询）；
 * 真实模型通过 app.ai.provider=spring-ai 切换。
 *
 * 输出刻意包含一条 MEDIUM + 一条 LOW，便于观察"整体风险取最高等级"。
 */
public class MockExpensePreReviewer implements ExpensePreReviewer {

    @Override
    public GeneratedPreReview review(PreReviewRequest request) {
        List<PreReviewFindingData> findings = List.of(
                new PreReviewFindingData("MISSING_INVOICE", "MEDIUM",
                        "报销单未附发票影像，请补充后复核",
                        "报销单附件列表为空，未发现发票影像"),
                new PreReviewFindingData("UNUSUAL_TIME", "LOW",
                        "提交时间不在常规工作时段",
                        "提交时间落在非工作时段"));
        return new GeneratedPreReview(findings, "mock-deterministic", 0.88);
    }
}
