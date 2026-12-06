package com.example.erp.domain.expense;

import com.example.erp.domain.shared.DomainException;

/** 预算超支异常。 */
public class BudgetExceededException extends DomainException {

    public BudgetExceededException(String orgId, String categoryCode, String period,
                                   String available, String required) {
        super("预算不足[" + orgId + "/" + categoryCode + "/" + period + "]：可用" + available + "，需占用" + required);
    }
}
