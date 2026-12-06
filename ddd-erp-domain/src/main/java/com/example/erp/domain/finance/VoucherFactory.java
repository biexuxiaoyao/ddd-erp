package com.example.erp.domain.finance;

import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.model.Money;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 凭证工厂：保证"创建即平衡"。分录数据由各业务上下文按记账模板提供，
 * 工厂负责组装、行号编号、借贷平衡校验——不平衡的凭证根本无法被创建。
 */
public class VoucherFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public Voucher create(String bizType, String bizDocNo, LocalDate date, String period, List<VoucherEntryData> entryData) {
        if (entryData == null || entryData.size() < 2) {
            throw new DomainException("凭证至少需要借贷两行分录");
        }
        Voucher voucher = new Voucher("V-" + SEQ.incrementAndGet(), bizType, bizDocNo, date, period);
        int lineNo = 1;
        for (VoucherEntryData data : entryData) {
            Money debit = data.debit() != null ? data.debit() : Money.zero();
            Money credit = data.credit() != null ? data.credit() : Money.zero();
            if (debit.amount().compareTo(credit.amount()) == 0) {
                throw new DomainException("分录借贷金额不能同时为0或相等(须一边为0): " + data.accountCode());
            }
            voucher.addEntry(new VoucherEntry(lineNo++, data.accountCode(), data.accountName(),
                    debit, credit, data.auxiliaryType(), data.auxiliaryCode(), data.summary()));
        }
        voucher.post();
        return voucher;
    }

    /** 分录入参（借贷模板）。 */
    public record VoucherEntryData(String accountCode, String accountName, Money debit, Money credit,
                                   String auxiliaryType, String auxiliaryCode, String summary) {
    }
}
