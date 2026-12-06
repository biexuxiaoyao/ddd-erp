package com.example.erp.domain.finance;

import com.example.erp.domain.shared.Entity;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/**
 * 凭证分录行——凭证聚合内的实体。
 * 每行要么是借方金额(debit>0, credit=0)，要么是贷方(credit>0, debit=0)；
 * auxiliaryType/auxiliaryCode 是 ERP 常见的"辅助核算"维度（客户/供应商/部门），
 * 应收应付明细账由辅助核算维度派生，不必单独建模聚合。
 */
@Getter
public class VoucherEntry extends Entity<Integer> {

    private final int lineNo;
    private final String accountCode;
    private final String accountName;
    private final Money debit;
    private final Money credit;
    private final String auxiliaryType;
    private final String auxiliaryCode;
    private final String summary;

    VoucherEntry(int lineNo, String accountCode, String accountName, Money debit, Money credit,
                 String auxiliaryType, String auxiliaryCode, String summary) {
        this.lineNo = lineNo;
        this.accountCode = accountCode;
        this.accountName = accountName;
        this.debit = debit;
        this.credit = credit;
        this.auxiliaryType = auxiliaryType;
        this.auxiliaryCode = auxiliaryCode;
        this.summary = summary;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static VoucherEntry reconstitute(int lineNo, String accountCode, String accountName,
                                            Money debit, Money credit, String auxiliaryType,
                                            String auxiliaryCode, String summary) {
        return new VoucherEntry(lineNo, accountCode, accountName, debit, credit, auxiliaryType, auxiliaryCode, summary);
    }

    @Override
    public Integer getId() {
        return lineNo;
    }
}
