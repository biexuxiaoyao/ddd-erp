package com.example.erp.infrastructure.ai;

import com.example.erp.application.finance.memo.GeneratedVoucherMemo;
import com.example.erp.application.finance.memo.VoucherMemoAdvisor;
import com.example.erp.application.finance.memo.VoucherMemoRequest;

/**
 * 确定性凭证摘要顾问：默认启用，无需 API Key、无网络、可重复。
 *
 * 输出的摘要刻意不含数字、日期与"借/贷"字样，
 * 保证默认配置下一定通过领域护栏（否则演示一启动就 400，反而掩盖了真实规则）。
 */
public class MockVoucherMemoAdvisor implements VoucherMemoAdvisor {

    @Override
    public GeneratedVoucherMemo advise(VoucherMemoRequest request) {
        String businessType = request.businessType() == null ? "" : request.businessType();
        String text;
        if (businessType.contains("采购") || businessType.contains("PURCHASE")) {
            text = "采购入库成本结转";
        } else if (businessType.contains("销售") || businessType.contains("SALES")) {
            text = "销售出库收入结转";
        } else if (businessType.contains("费用") || businessType.contains("EXPENSE")) {
            text = "员工费用报销结转";
        } else if (businessType.contains("收款") || businessType.contains("RECEIPT")) {
            text = "客户回款到账确认";
        } else if (businessType.contains("付款") || businessType.contains("PAYMENT")) {
            text = "供应商货款支付结算";
        } else {
            text = "业务单据入账摘要";
        }
        return new GeneratedVoucherMemo(text, 0.88);
    }
}
