package com.example.erp.domain.finance;

import com.example.erp.domain.shared.Entity;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/** 总账发生额记录（只增不改——审计要求）：科目维度登记每笔分录。 */
@Getter
public class LedgerEntry extends Entity<Long> {

    private final Long id;
    private final String period;
    private final String accountCode;
    private final Money debit;
    private final Money credit;
    private final String voucherNo;
    private final String bizDocNo;

    LedgerEntry(Long id, String period, String accountCode, Money debit, Money credit,
                String voucherNo, String bizDocNo) {
        this.id = id;
        this.period = period;
        this.accountCode = accountCode;
        this.debit = debit;
        this.credit = credit;
        this.voucherNo = voucherNo;
        this.bizDocNo = bizDocNo;
    }

    public static LedgerEntry create(String period, String accountCode, Money debit, Money credit,
                                     String voucherNo, String bizDocNo) {
        return new LedgerEntry(null, period, accountCode, debit, credit, voucherNo, bizDocNo);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static LedgerEntry reconstitute(Long id, String period, String accountCode, Money debit,
                                           Money credit, String voucherNo, String bizDocNo) {
        return new LedgerEntry(id, period, accountCode, debit, credit, voucherNo, bizDocNo);
    }

    @Override
    public Long getId() {
        return id;
    }
}
