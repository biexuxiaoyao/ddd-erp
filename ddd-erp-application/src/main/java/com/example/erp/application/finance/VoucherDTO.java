package com.example.erp.application.finance;

import com.example.erp.domain.finance.Voucher;
import com.example.erp.domain.finance.VoucherEntry;

import java.time.LocalDate;
import java.util.List;

/** 凭证查询结果。 */
public record VoucherDTO(String voucherNo, String bizType, String bizDocNo, LocalDate voucherDate,
                         String period, String status, String statusDesc,
                         String totalDebit, String totalCredit, List<EntryDTO> entries) {

    public record EntryDTO(int lineNo, String accountCode, String accountName, String debit, String credit,
                           String auxiliaryType, String auxiliaryCode, String summary) {
    }

    public static VoucherDTO from(Voucher voucher) {
        List<EntryDTO> entries = voucher.getEntries().stream().map(VoucherDTO::toEntry).toList();
        return new VoucherDTO(voucher.getId(), voucher.getBizType(), voucher.getBizDocNo(),
                voucher.getVoucherDate(), voucher.getPeriod(), voucher.getStatus().name(),
                voucher.getStatus().getDescription(), voucher.totalDebit().toString(),
                voucher.totalCredit().toString(), entries);
    }

    private static EntryDTO toEntry(VoucherEntry e) {
        return new EntryDTO(e.getLineNo(), e.getAccountCode(), e.getAccountName(),
                e.getDebit().toString(), e.getCredit().toString(),
                e.getAuxiliaryType(), e.getAuxiliaryCode(), e.getSummary());
    }
}
