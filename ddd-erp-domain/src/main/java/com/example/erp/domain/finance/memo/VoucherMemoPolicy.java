package com.example.erp.domain.finance.memo;

import com.example.erp.domain.shared.DomainException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 凭证摘要护栏（领域规约）——读路径的"只读建议"也要有领域规则。
 *
 * 为什么摘要需要约束？
 * 凭证摘要会进入总账、报表、审计底稿。AI 若把金额或日期写进摘要，
 * 一旦与凭证分录/记账期间不一致，就会制造"看起来像证据、其实是幻觉"的审计风险；
 * 出现"借/贷"字样则容易让摘要被误读为分录方向。
 *
 * 规则（全部属于【财务】领域，不写在提示词里）：
 * 1. 长度 8~50 字：太短无信息量，太长不像摘要；
 * 2. 不得包含数字/金额：摘要只描述业务，不承载金额（金额以分录为准）；
 * 3. 不得包含日期：日期以凭证日期/会计期间为准；
 * 4. 不得包含"借""贷"字样：方向由分录决定，摘要不参与记账语义；
 * 5. confidence < 0.65 追加"建议人工复核"——护栏只能收紧，不能替人签字。
 *
 * 本类不涉及任何持久化：读路径没有需要保护的不变量，也没有聚合状态，
 * 因此不需要聚合、仓储或领域事件（对比场景 A 的 ExpensePreReview）。
 */
public class VoucherMemoPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 50;
    public static final double MIN_CONFIDENCE = 0.65;
    public static final String LOW_CONFIDENCE_WARNING = "建议人工复核";

    /** 阿拉伯数字与全角数字：金额/数量/日期都会命中。 */
    private static final Pattern DIGIT_PATTERN = Pattern.compile("[0-9０-９]");

    /** 金额写法：货币符号，或"一百元/五十元"这类中文数字金额（避免误伤"电子元件"）。 */
    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile("[¥￥$€]|[零〇一二三四五六七八九十百千万两]+元");

    /** 常见日期写法；中文数字日期（十二月/二〇二六年）单独匹配，便于给出准确提示。 */
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\d{4}\\s*[-/年.]\\s*\\d{1,2}|\\d{1,2}\\s*月\\s*\\d{1,2}\\s*日"
                    + "|[零〇一二三四五六七八九十]{1,3}[月日]"
                    + "|[零〇一二三四五六七八九十]{2,4}年");

    /** "借/贷"是记账方向语义，不应出现在摘要里。 */
    private static final Pattern DEBIT_CREDIT_PATTERN = Pattern.compile("[借贷]");

    /** 返回全部违规项；空列表表示合规。 */
    public List<String> violations(String text) {
        List<String> violations = new ArrayList<>();
        if (text == null || text.isBlank()) {
            violations.add("摘要不能为空");
            return violations;
        }
        String value = text.trim();
        int length = value.codePointCount(0, value.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            violations.add("摘要长度需在 " + MIN_LENGTH + "~" + MAX_LENGTH + " 字之间，实际 " + length);
        }
        if (DATE_PATTERN.matcher(value).find()) {
            violations.add("摘要中不得包含日期（日期以凭证日期/会计期间为准）");
        }
        if (AMOUNT_PATTERN.matcher(value).find()) {
            violations.add("摘要中不得包含金额（金额以分录为准，避免不一致）");
        }
        if (DIGIT_PATTERN.matcher(value).find()) {
            violations.add("摘要中不得包含数字（数字会与凭证金额/期间产生不一致风险）");
        }
        if (DEBIT_CREDIT_PATTERN.matcher(value).find()) {
            violations.add("摘要中不得包含\"借/贷\"字样（记账方向由分录决定）");
        }
        return violations;
    }

    /**
     * 对 AI 建议做"收紧"处理：不合规直接拒绝，低置信度追加人工复核提示。
     * 返回新的值对象（值对象不可变），绝不静默修改模型的原文。
     */
    public VoucherMemoSuggestion review(VoucherMemoSuggestion suggestion) {
        List<String> violations = violations(suggestion.text());
        if (!violations.isEmpty()) {
            throw new DomainException("AI 摘要未通过财务校验：" + String.join("；", violations));
        }
        if (suggestion.confidence() < MIN_CONFIDENCE) {
            List<String> warnings = new ArrayList<>(suggestion.warnings());
            warnings.add(LOW_CONFIDENCE_WARNING);
            return new VoucherMemoSuggestion(suggestion.text(), suggestion.confidence(), warnings);
        }
        return suggestion;
    }
}
