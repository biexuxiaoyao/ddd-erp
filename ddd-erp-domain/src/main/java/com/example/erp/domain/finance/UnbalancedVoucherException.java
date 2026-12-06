package com.example.erp.domain.finance;

import com.example.erp.domain.shared.DomainException;

/** 借贷不平衡异常——凭证聚合核心不变量被破坏。 */
public class UnbalancedVoucherException extends DomainException {

    public UnbalancedVoucherException(String voucherNo, String debit, String credit) {
        super("凭证[" + voucherNo + "]借贷不平：借方合计" + debit + "，贷方合计" + credit);
    }
}
