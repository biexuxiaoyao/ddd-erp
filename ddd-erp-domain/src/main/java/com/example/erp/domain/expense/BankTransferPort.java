package com.example.erp.domain.expense;

import com.example.erp.domain.shared.model.Money;

/**
 * 银行转账端口（费控打款）——防腐层接口声明在领域层。
 * 真实实现对接银企直连/网银 SDK；熔断与限流属于基础设施关注点，由适配器内部治理。
 */
public interface BankTransferPort {

    BankTransferResult transfer(BankTransferRequest request);

    record BankTransferRequest(String requestNo, String payeeAccount, Money amount, String summary) {
    }

    record BankTransferResult(boolean success, String bankTxnNo, String message) {
    }
}
