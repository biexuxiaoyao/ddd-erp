package com.example.erp.domain.finance.memo;

import com.example.erp.domain.shared.DomainException;

import java.util.List;

/**
 * 凭证摘要建议值对象（读路径，只读建议）。
 *
 * DDD 要点：
 * 1. 这是"一次 AI 建议"的完整快照：文本 + 置信度 + 护栏提示；
 * 2. 只做结构性校验（非空、置信度区间），
 *    业务合规（长度/数字/日期/借贷字样）交给 {@link VoucherMemoPolicy}；
 * 3. warnings 是"护栏附加的说明"，不是模型输出——模型无权决定是否提示人工复核。
 */
public record VoucherMemoSuggestion(String text, double confidence, List<String> warnings) {

    public VoucherMemoSuggestion {
        if (text == null || text.isBlank()) {
            throw new DomainException("凭证摘要建议不能为空");
        }
        if (confidence < 0 || confidence > 1) {
            throw new DomainException("置信度必须在 0~1 之间: " + confidence);
        }
        text = text.trim();
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
