package com.example.erp.domain.expense.event;

import com.example.erp.domain.shared.event.AbstractDomainEvent;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/** 费用已批准事件 → 预算上下文占用额度（同事务，超预算则审批失败回滚）。 */
@Getter
public class ExpenseApprovedEvent extends AbstractDomainEvent {

    private final String requestNo;
    private final String orgId;
    private final String categoryCode;
    private final Money amount;
    private final String applicant;

    public ExpenseApprovedEvent(String requestNo, String orgId, String categoryCode,
                                Money amount, String applicant) {
        this.requestNo = requestNo;
        this.orgId = orgId;
        this.categoryCode = categoryCode;
        this.amount = amount;
        this.applicant = applicant;
    }
}
