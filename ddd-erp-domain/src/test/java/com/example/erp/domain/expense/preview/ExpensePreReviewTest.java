package com.example.erp.domain.expense.preview;

import com.example.erp.domain.expense.preview.event.PreReviewAcceptedEvent;
import com.example.erp.domain.expense.preview.event.PreReviewGeneratedEvent;
import com.example.erp.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 费用预审聚合：风险定级、状态机、reviewer 必填、条数上限。 */
class ExpensePreReviewTest {

    private PreReviewFinding finding(String code, RiskSeverity severity) {
        return new PreReviewFinding(code, severity, "风险说明", "报销单中的证据");
    }

    private ExpensePreReview generated() {
        return ExpensePreReview.generate("EXP-1",
                List.of(finding("MISSING_INVOICE", RiskSeverity.MEDIUM)), "mock", 0.9);
    }

    @Test
    void 整体风险由findings最高等级计算而不是模型自评() {
        ExpensePreReview review = ExpensePreReview.generate("EXP-1",
                List.of(finding("UNUSUAL_TIME", RiskSeverity.LOW),
                        finding("MISSING_INVOICE", RiskSeverity.HIGH)),
                "mock", 0.9);

        assertEquals(RiskSeverity.HIGH, review.getOverallRisk());
        assertTrue(review.isHighRisk());
    }

    @Test
    void 无风险条目时整体风险为低并仍生成报告() {
        ExpensePreReview review = ExpensePreReview.generate("EXP-1", List.of(), "mock", 0.9);

        assertEquals(RiskSeverity.LOW, review.getOverallRisk());
        assertTrue(review.getFindings().isEmpty());
        assertEquals(PreReviewStatus.GENERATED, review.getStatus());
    }

    @Test
    void 生成后处于已生成状态并发布事件() {
        ExpensePreReview review = generated();

        assertEquals(PreReviewStatus.GENERATED, review.getStatus());
        var events = review.pullDomainEvents();
        assertEquals(1, events.size());
        assertInstanceOf(PreReviewGeneratedEvent.class, events.get(0));
    }

    @Test
    void 超过五条结论被拒绝() {
        List<PreReviewFinding> six = List.of(
                finding("MISSING_INVOICE", RiskSeverity.LOW),
                finding("OVER_BUDGET", RiskSeverity.LOW),
                finding("POLICY_VIOLATION", RiskSeverity.LOW),
                finding("DUPLICATE_CLAIM", RiskSeverity.LOW),
                finding("UNUSUAL_TIME", RiskSeverity.LOW),
                finding("MISSING_INVOICE", RiskSeverity.MEDIUM));

        assertThrows(DomainException.class,
                () -> ExpensePreReview.generate("EXP-1", six, "mock", 0.9));
    }

    @Test
    void 采纳后不可重复处理且发布采纳事件() {
        ExpensePreReview review = generated();
        review.pullDomainEvents();

        review.accept("alice", "风险属实，已要求补充");

        assertEquals(PreReviewStatus.ACCEPTED, review.getStatus());
        assertEquals("alice", review.getReviewer());
        assertInstanceOf(PreReviewAcceptedEvent.class, review.pullDomainEvents().get(0));
        assertThrows(DomainException.class, () -> review.accept("bob", "再次采纳"));
        assertThrows(DomainException.class, () -> review.dismiss("bob", "再次忽略"));
    }

    @Test
    void 忽略后不可再采纳且必须记录原因() {
        ExpensePreReview review = generated();

        assertThrows(DomainException.class, () -> review.dismiss("alice", " "));

        review.dismiss("alice", "预审结论与事实不符");

        assertEquals(PreReviewStatus.DISMISSED, review.getStatus());
        assertEquals("预审结论与事实不符", review.getComment());
        assertThrows(DomainException.class, () -> review.accept("bob", "补采纳"));
    }

    @Test
    void 处理人必填() {
        ExpensePreReview acceptTarget = generated();
        ExpensePreReview dismissTarget = generated();

        assertThrows(DomainException.class, () -> acceptTarget.accept(null, "同意"));
        assertThrows(DomainException.class, () -> acceptTarget.accept(" ", "同意"));
        assertThrows(DomainException.class, () -> dismissTarget.dismiss("", "不认可"));
    }

    @Test
    void 置信度不足或越界拒绝生成() {
        List<PreReviewFinding> findings = List.of(finding("MISSING_INVOICE", RiskSeverity.MEDIUM));

        assertThrows(DomainException.class,
                () -> ExpensePreReview.generate("EXP-1", findings, "mock", 0.59));
        assertThrows(DomainException.class,
                () -> ExpensePreReview.generate("EXP-1", findings, "mock", 1.2));
    }

    @Test
    void 值对象拒绝白名单外的风险编码与空证据() {
        assertThrows(DomainException.class,
                () -> new PreReviewFinding("FAKE_CODE", RiskSeverity.LOW, "说明", "证据"));
        assertThrows(DomainException.class,
                () -> new PreReviewFinding("MISSING_INVOICE", RiskSeverity.LOW, "说明", " "));
        assertThrows(DomainException.class,
                () -> new PreReviewFinding("MISSING_INVOICE", null, "说明", "证据"));
    }
}
