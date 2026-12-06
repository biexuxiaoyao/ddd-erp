package com.example.erp.domain.expense.preview;

import com.example.erp.domain.shared.DomainException;

import java.util.Locale;
import java.util.Set;

/**
 * 费用预审风险条目值对象：经过领域校验后的结构化结论。
 *
 * DDD 要点：
 * 1. 值对象不可变、按值判等，天然适合表达"一条 AI 结论"；
 * 2. 结构 + 白名单在值对象里保证：任何已构造出来的条目一定合法；
 * 3. 集合级规则（条数上限、重复编码合并）在 {@link ExpensePreReviewPolicy} 里，
 *    两类规则分层演进、分别测试。
 *
 * 为什么要白名单而不是自由文本？
 * 下游（看板/统计/规则引擎）需要按 code 聚合，模型编造的新编码会让统计口径失控；
 * 有限集合才能让"AI 建议"进入可运营的流程。
 */
public record PreReviewFinding(String code, RiskSeverity severity, String message, String evidence) {

    /** 风险编码白名单：只允许这 5 类可运营的风险。 */
    public static final Set<String> ALLOWED_CODES = Set.of(
            "MISSING_INVOICE",
            "OVER_BUDGET",
            "POLICY_VIOLATION",
            "DUPLICATE_CLAIM",
            "UNUSUAL_TIME");

    public PreReviewFinding {
        if (code == null || code.isBlank()) {
            throw new DomainException("风险编码不能为空");
        }
        code = code.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_CODES.contains(code)) {
            throw new DomainException("未知的风险编码[" + code + "]，白名单为 " + ALLOWED_CODES);
        }
        if (severity == null) {
            throw new DomainException("风险等级不能为空");
        }
        if (message == null || message.isBlank()) {
            throw new DomainException("风险说明不能为空");
        }
        if (evidence == null || evidence.isBlank()) {
            throw new DomainException("风险[" + code + "]必须给出证据，AI 不得只给结论");
        }
        message = message.trim();
        evidence = evidence.trim();
    }
}
