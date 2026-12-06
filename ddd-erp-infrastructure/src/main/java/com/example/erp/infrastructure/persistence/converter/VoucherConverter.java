package com.example.erp.infrastructure.persistence.converter;

import com.example.erp.domain.finance.Voucher;
import com.example.erp.domain.finance.VoucherEntry;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.po.VoucherEntryPO;
import com.example.erp.infrastructure.persistence.po.VoucherPO;

import java.util.ArrayList;

/** 凭证聚合 ↔ PO 转换器（分录创建后不可变，只做新建组装）。 */
public final class VoucherConverter {

    private VoucherConverter() {
    }

    public static VoucherPO toPO(Voucher voucher) {
        VoucherPO po = new VoucherPO();
        po.setVoucherNo(voucher.getId());
        po.setBizType(voucher.getBizType());
        po.setBizDocNo(voucher.getBizDocNo());
        po.setVoucherDate(voucher.getVoucherDate());
        po.setPeriod(voucher.getPeriod());
        po.setStatus(voucher.getStatus());
        po.setEntries(new ArrayList<>(voucher.getEntries().stream().map(e -> toEntryPO(e, po)).toList()));
        return po;
    }

    public static void copy(Voucher source, VoucherPO target) {
        target.setStatus(source.getStatus());
    }

    public static Voucher toAggregate(VoucherPO po) {
        Voucher voucher = Voucher.reconstitute(po.getVoucherNo(), po.getBizType(), po.getBizDocNo(),
                po.getVoucherDate(), po.getPeriod(), po.getStatus());
        for (VoucherEntryPO e : po.getEntries()) {
            voucher.restoreEntry(VoucherEntry.reconstitute(e.getLineNo(), e.getAccountCode(), e.getAccountName(),
                    Money.of(e.getDebit()), Money.of(e.getCredit()), e.getAuxiliaryType(),
                    e.getAuxiliaryCode(), e.getSummary()));
        }
        return voucher;
    }

    private static VoucherEntryPO toEntryPO(VoucherEntry entry, VoucherPO po) {
        VoucherEntryPO entryPO = new VoucherEntryPO();
        entryPO.setLineNo(entry.getLineNo());
        entryPO.setAccountCode(entry.getAccountCode());
        entryPO.setAccountName(entry.getAccountName());
        entryPO.setDebit(entry.getDebit().amount());
        entryPO.setCredit(entry.getCredit().amount());
        entryPO.setAuxiliaryType(entry.getAuxiliaryType());
        entryPO.setAuxiliaryCode(entry.getAuxiliaryCode());
        entryPO.setSummary(entry.getSummary());
        entryPO.setVoucher(po);
        return entryPO;
    }
}
