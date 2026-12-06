package com.example.erp.application.finance.memo;

import java.util.List;

/**
 * 摘要建议请求：只含"写摘要真正需要的上下文"。
 *
 * 设计要点：
 * 1. 不传凭证金额：金额会诱导模型把数字写进摘要，而摘要规则明确禁止数字；
 * 2. 不传凭证号/日期：日期有同样的污染风险，且对"写摘要"没有帮助；
 * 3. accountNames 只是科目名称列表，用于让摘要贴合业务（如"采购入库""费用报销"）。
 */
public record VoucherMemoRequest(String businessType, List<String> accountNames, String summaryHint) {

    public VoucherMemoRequest {
        accountNames = accountNames == null ? List.of() : List.copyOf(accountNames);
    }
}
