package com.example.erp.infrastructure.ai;

import com.example.erp.application.expense.preview.GeneratedPreReview;
import com.example.erp.application.expense.preview.PreReviewRequest;
import com.example.erp.application.finance.memo.GeneratedVoucherMemo;
import com.example.erp.application.finance.memo.VoucherMemoRequest;
import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.ExpensePreReviewPolicy;
import com.example.erp.domain.expense.preview.PreReviewFinding;
import com.example.erp.domain.expense.preview.RiskSeverity;
import com.example.erp.domain.finance.memo.VoucherMemoPolicy;
import com.example.erp.domain.finance.memo.VoucherMemoSuggestion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 默认 Mock 适配器必须能走通"端口 → 领域护栏 → 聚合"的完整闭环（离线、无需 Key）。 */
class MockAiAdaptersTest {

    @Test
    void Mock预审结果通过护栏与聚合() {
        GeneratedPreReview generated = new MockExpensePreReviewer().review(
                new PreReviewRequest("EXP-1", "ORG-1", "TRAVEL", "¥320.00", "出差交通费"));

        List<PreReviewFinding> findings = new ExpensePreReviewPolicy().sanitize(generated.findings());
        ExpensePreReview review = ExpensePreReview.generate("EXP-1", findings,
                generated.model(), generated.confidence());

        assertEquals(2, review.getFindings().size());
        assertEquals(RiskSeverity.MEDIUM, review.getOverallRisk());
        assertEquals("mock-deterministic", generated.model());
    }

    @Test
    void Mock摘要在各种业务类型下都通过财务护栏() {
        VoucherMemoPolicy policy = new VoucherMemoPolicy();
        MockVoucherMemoAdvisor advisor = new MockVoucherMemoAdvisor();

        for (String businessType : List.of("采购", "销售", "费用", "收款", "付款", "其他")) {
            GeneratedVoucherMemo generated = advisor.advise(
                    new VoucherMemoRequest(businessType, List.of("1405 库存商品"), "业务单据"));
            VoucherMemoSuggestion suggestion = new VoucherMemoSuggestion(
                    generated.text(), generated.confidence(), List.of());

            assertDoesNotThrow(() -> policy.review(suggestion), "业务类型 " + businessType + " 的 Mock 摘要应合规");
            assertTrue(suggestion.text().length() >= VoucherMemoPolicy.MIN_LENGTH);
        }
    }
}
