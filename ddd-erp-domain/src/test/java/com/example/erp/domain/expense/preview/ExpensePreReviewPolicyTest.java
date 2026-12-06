package com.example.erp.domain.expense.preview;

import com.example.erp.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 预审护栏：把模型原始输出清洗成合法值对象，任何一条不合规都整份拒绝。 */
class ExpensePreReviewPolicyTest {

    private final ExpensePreReviewPolicy policy = new ExpensePreReviewPolicy();

    private PreReviewFindingData data(String code, String severity, String message, String evidence) {
        return new PreReviewFindingData(code, severity, message, evidence);
    }

    @Test
    void 合规条目被规范化后通过() {
        List<PreReviewFinding> findings = policy.sanitize(List.of(
                data(" missing_invoice ", " medium ", " 未附发票影像 ", " 附件列表为空 ")));

        assertEquals(1, findings.size());
        assertEquals("MISSING_INVOICE", findings.get(0).code());
        assertEquals(RiskSeverity.MEDIUM, findings.get(0).severity());
        assertEquals("未附发票影像", findings.get(0).message());
        assertEquals("附件列表为空", findings.get(0).evidence());
    }

    @Test
    void 未知风险编码被拒绝() {
        assertThrows(DomainException.class, () -> policy.sanitize(List.of(
                data("FAKE_RISK", "LOW", "说明", "证据"))));
    }

    @Test
    void 证据为空被拒绝() {
        assertThrows(DomainException.class, () -> policy.sanitize(List.of(
                data("MISSING_INVOICE", "LOW", "说明", "  "))));
    }

    @Test
    void 严重级别为空或非法被拒绝() {
        assertThrows(DomainException.class, () -> policy.sanitize(List.of(
                data("MISSING_INVOICE", null, "说明", "证据"))));
        assertThrows(DomainException.class, () -> policy.sanitize(List.of(
                data("MISSING_INVOICE", "CRITICAL", "说明", "证据"))));
    }

    @Test
    void 超过五条被拒绝() {
        List<PreReviewFindingData> six = List.of(
                data("MISSING_INVOICE", "LOW", "说明", "证据"),
                data("OVER_BUDGET", "LOW", "说明", "证据"),
                data("POLICY_VIOLATION", "LOW", "说明", "证据"),
                data("DUPLICATE_CLAIM", "LOW", "说明", "证据"),
                data("UNUSUAL_TIME", "LOW", "说明", "证据"),
                data("MISSING_INVOICE", "MEDIUM", "说明", "证据"));

        assertThrows(DomainException.class, () -> policy.sanitize(six));
    }

    @Test
    void 相同编码重复出现时保留更严重的一条() {
        List<PreReviewFinding> findings = policy.sanitize(List.of(
                data("MISSING_INVOICE", "MEDIUM", "说明", "证据A"),
                data("MISSING_INVOICE", "HIGH", "说明", "证据B"),
                data("UNUSUAL_TIME", "LOW", "说明", "证据C")));

        assertEquals(2, findings.size());
        PreReviewFinding merged = findings.stream()
                .filter(f -> f.code().equals("MISSING_INVOICE"))
                .findFirst().orElseThrow();
        assertEquals(RiskSeverity.HIGH, merged.severity());
        assertEquals("证据B", merged.evidence());
    }

    @Test
    void 缺少findings或存在空条目被拒绝() {
        assertThrows(DomainException.class, () -> policy.sanitize(null));
        assertThrows(DomainException.class, () -> policy.sanitize(java.util.Arrays.asList(
                data("MISSING_INVOICE", "LOW", "说明", "证据"), null)));
    }
}
