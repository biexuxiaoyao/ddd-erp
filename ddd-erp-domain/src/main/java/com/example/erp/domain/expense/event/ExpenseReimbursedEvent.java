package com.example.erp.domain.expense.event;

import com.example.erp.domain.shared.event.AbstractDomainEvent;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/** 费用已报销事件 → 预算消耗 + 财务生成凭证（借:管理费用, 贷:其他应付款-员工）。 */
@Getter
public class ExpenseReimbursedEvent extends AbstractDomainEvent {

    private final String requestNo;
    private final String orgId;
    private final String categoryCode;
    private final Money amount;
    private final String applicant;

    public ExpenseReimbursedEvent(String requestNo, String orgId, String categoryCode,
                                  Money amount, String applicant) {
        this.requestNo = requestNo;
        this.orgId = orgId;
        this.categoryCode = categoryCode;
        this.amount = amount;
        this.applicant = applicant;
    }
}
