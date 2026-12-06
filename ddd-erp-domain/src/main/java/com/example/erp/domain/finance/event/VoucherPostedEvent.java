package com.example.erp.domain.finance.event;

import com.example.erp.domain.finance.VoucherEntry;
import com.example.erp.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

import java.util.List;

/** 凭证已过账事件：总账据此登记发生额；下游（报表/数仓/金税）经本地消息表异步同步。 */
@Getter
public class VoucherPostedEvent extends AbstractDomainEvent {

    private final String voucherNo;
    private final String bizType;
    private final String bizDocNo;
    private final String period;
    private final List<VoucherEntry> entries;

    public VoucherPostedEvent(String voucherNo, String bizType, String bizDocNo,
                              String period, List<VoucherEntry> entries) {
        this.voucherNo = voucherNo;
        this.bizType = bizType;
        this.bizDocNo = bizDocNo;
        this.period = period;
        this.entries = entries;
    }
}
