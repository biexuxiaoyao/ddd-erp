package com.example.erp.application.finance.memo;

import com.example.erp.domain.finance.memo.VoucherMemoPolicy;
import com.example.erp.domain.finance.memo.VoucherMemoSuggestion;
import com.example.erp.domain.shared.DomainException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 凭证摘要辅助用例（读路径，只读建议）。
 *
 * 为什么这个用例没有聚合、仓储、事务、领域事件？
 * 1. 它不改变任何业务状态——只把"模型文本"翻译成"合规的建议"返回给会计；
 * 2. 没有需要跨事务保护的聚合不变量，摘要规则是一次性的输入校验（规约）；
 * 3. 会计确认后仍走原有记账流程写凭证——AI 不参与写库。
 * 换句话说：没有状态变更，就没有聚合/仓储存在的理由；这不是"少写了"，而是刻意取舍。
 *
 * 流程：参数校验 → 调 AI 端口 → 领域护栏（长度/数字/日期/借贷/置信度）→ 返回建议。
 */
@Service
@RequiredArgsConstructor
public class VoucherMemoAssistService {

    private final VoucherMemoAdvisor voucherMemoAdvisor;
    private final VoucherMemoPolicy voucherMemoPolicy;

    public VoucherMemoSuggestion suggest(String businessType, List<String> accountNames, String summaryHint) {
        if (businessType == null || businessType.isBlank()) {
            throw new DomainException("业务类型不能为空");
        }
        GeneratedVoucherMemo generated = voucherMemoAdvisor.advise(
                new VoucherMemoRequest(businessType.trim(), accountNames, summaryHint));
        // 先转值对象（结构校验），再过领域护栏（业务规则），顺序与写路径一致
        VoucherMemoSuggestion suggestion = new VoucherMemoSuggestion(
                generated.text(), generated.confidence(), List.of());
        return voucherMemoPolicy.review(suggestion);
    }
}
