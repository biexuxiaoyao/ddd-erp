package com.example.erp.application.finance;

import com.example.erp.domain.expense.event.ExpenseReimbursedEvent;
import com.example.erp.domain.purchase.event.PurchaseReceivedEvent;
import com.example.erp.domain.sales.event.SalesShippedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 财务事件监听器：业务事实 → 凭证（业财一体化的接缝）。 */
@Component
@RequiredArgsConstructor
public class VoucherEventHandler {

    private final VoucherPostingService voucherPostingService;

    @EventListener
    @Transactional
    public void onPurchaseReceived(PurchaseReceivedEvent event) {
        voucherPostingService.postPurchaseReceipt(event);
    }

    @EventListener
    @Transactional
    public void onSalesShipped(SalesShippedEvent event) {
        voucherPostingService.postSalesShipment(event);
    }

    @EventListener
    @Transactional
    public void onExpenseReimbursed(ExpenseReimbursedEvent event) {
        voucherPostingService.postExpenseReimbursement(event);
    }
}
