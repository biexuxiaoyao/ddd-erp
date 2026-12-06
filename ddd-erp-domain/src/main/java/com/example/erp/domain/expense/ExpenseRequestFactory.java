package com.example.erp.domain.expense;

import java.util.concurrent.atomic.AtomicLong;

/** 费用申请工厂。 */
public class ExpenseRequestFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public ExpenseRequest create(String orgId, String applicant, String categoryCode,
                                 com.example.erp.domain.shared.model.Money amount, String reason) {
        return new ExpenseRequest("EXP-" + SEQ.incrementAndGet(), orgId, applicant, categoryCode, amount, reason);
    }
}
