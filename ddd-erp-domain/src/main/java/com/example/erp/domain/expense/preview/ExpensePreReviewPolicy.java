package com.example.erp.domain.expense.preview;

import com.example.erp.domain.shared.DomainException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 费用预审护栏（领域规约）。
 *
 * AI 接入的核心风险不是"生成不出来"，而是"生成了一份看起来专业、实则不可靠的报告"：
 * 编造发票号、凭空给出低风险结论、evidence 为空却要求财务照做。
 * 因此把规则放在领域层，而不是只写在提示词里——提示词会被绕过/漂移，领域校验不会。
 *
 * 本类只做"把模型原始输出转成合法值对象"：
 * 1. 条数上限（超过 5 条说明模型在发散，整份结果不可用）；
 * 2. code 必须在白名单内（否则下游统计口径失控）；
 * 3. severity 必须能映射到枚举（模型返回 "CRITICAL" 之类一律拒绝）；
 * 4. evidence 必填（没有证据的结论等于幻觉）；
 * 5. 相同 code 重复出现时保留【更严重】的那条——护栏只能收紧，不能放松。
 */
public class ExpensePreReviewPolicy {

    /** 与聚合保持一致：一份预审最多 5 条结论。 */
    public static final int MAX_FINDINGS = ExpensePreReview.MAX_FINDINGS;

    /**
     * 校验 + 清洗模型返回的原始条目，返回可以进入聚合的值对象列表。
     *
     * @throws DomainException 任何一条不合规都整份拒绝（不做"悄悄丢弃"）：
     *                         AI 输出被人为裁剪过的报告比失败更危险。
     */
    public List<PreReviewFinding> sanitize(List<PreReviewFindingData> rawFindings) {
        if (rawFindings == null) {
            throw new DomainException("AI 预审结果缺少 findings 字段");
        }
        if (rawFindings.size() > MAX_FINDINGS) {
            throw new DomainException("AI 预审结论过多（" + rawFindings.size() + " > " + MAX_FINDINGS + "），整份结果不可用");
        }

        Map<String, PreReviewFinding> findingsByCode = new LinkedHashMap<>();
        for (PreReviewFindingData raw : rawFindings) {
            if (raw == null) {
                throw new DomainException("AI 预审返回了空条目");
            }
            String code = normalizeCode(raw.code());
            RiskSeverity severity = parseSeverity(raw.severity());
            if (raw.evidence() == null || raw.evidence().isBlank()) {
                throw new DomainException("风险[" + code + "]缺少证据，拒绝入库");
            }
            if (raw.message() == null || raw.message().isBlank()) {
                throw new DomainException("风险[" + code + "]缺少说明，拒绝入库");
            }
            PreReviewFinding finding = new PreReviewFinding(code, severity, raw.message(), raw.evidence());
            // 同一编码重复出现：保留更严重的一条，避免模型用"低风险重复项"稀释真实风险
            findingsByCode.merge(finding.code(), finding,
                    (existing, incoming) -> incoming.severity().isHigherThan(existing.severity()) ? incoming : existing);
        }
        return List.copyOf(findingsByCode.values());
    }

    private String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new DomainException("风险编码不能为空");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!PreReviewFinding.ALLOWED_CODES.contains(normalized)) {
            throw new DomainException("AI 预审返回了未知风险编码[" + code + "]，白名单为 " + PreReviewFinding.ALLOWED_CODES);
        }
        return normalized;
    }

    private RiskSeverity parseSeverity(String severity) {
        if (severity == null || severity.isBlank()) {
            throw new DomainException("风险等级不能为空");
        }
        try {
            return RiskSeverity.valueOf(severity.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DomainException("未知的风险等级[" + severity + "]，只允许 LOW/MEDIUM/HIGH");
        }
    }
}
