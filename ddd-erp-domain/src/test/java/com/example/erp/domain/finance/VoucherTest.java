package com.example.erp.domain.finance;

import com.example.erp.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 凭证聚合测试：借贷必平不变量、过账不可变、重复过账守卫。 */
class VoucherTest {

    private Voucher balancedVoucher() {
        Voucher voucher = new Voucher("V-1", "TEST", "BIZ-1", LocalDate.now(), "2026-12");
        voucher.restoreEntry(new VoucherEntry(1, "1405", "库存商品", Money.ofYuan("45200"), Money.zero(), null, null, "入库"));
        voucher.restoreEntry(new VoucherEntry(2, "2202", "应付账款", Money.zero(), Money.ofYuan("45200"), null, null, "应付"));
        return voucher;
    }

    @Test
    void 借贷平衡的凭证可以过账() {
        Voucher voucher = balancedVoucher();
        voucher.post();
        assertEquals(VoucherStatus.POSTED, voucher.getStatus());
        assertEquals(Money.ofYuan("45200"), voucher.totalDebit());
        assertEquals(Money.ofYuan("45200"), voucher.totalCredit());
    }

    @Test
    void 借贷不平衡的凭证过账被拒绝() {
        Voucher voucher = new Voucher("V-2", "TEST", "BIZ-2", LocalDate.now(), "2026-12");
        voucher.restoreEntry(new VoucherEntry(1, "1405", "库存商品", Money.ofYuan("100"), Money.zero(), null, null, ""));
        voucher.restoreEntry(new VoucherEntry(2, "2202", "应付账款", Money.zero(), Money.ofYuan("99"), null, null, ""));
        assertThrows(UnbalancedVoucherException.class, voucher::post);
    }

    @Test
    void 已过账凭证禁止修改与重复过账() {
        Voucher voucher = balancedVoucher();
        voucher.post();
        assertThrows(com.example.erp.domain.shared.DomainException.class,
                () -> voucher.addEntry(new VoucherEntry(3, "1002", "银行存款", Money.zero(), Money.ofYuan("1"), null, null, "")));
        assertThrows(com.example.erp.domain.shared.DomainException.class, voucher::post);
    }

    @Test
    void 工厂创建的凭证必然借贷平衡() {
        VoucherFactory factory = new VoucherFactory();
        List<VoucherFactory.VoucherEntryData> entries = List.of(
                new VoucherFactory.VoucherEntryData("1122", "应收账款", Money.ofYuan("113"), Money.zero(), null, null, ""),
                new VoucherFactory.VoucherEntryData("6001", "主营业务收入", Money.zero(), Money.ofYuan("100"), null, null, ""),
                new VoucherFactory.VoucherEntryData("222102", "销项税", Money.zero(), Money.ofYuan("13"), null, null, ""));
        Voucher voucher = factory.create("TEST", "BIZ-3", LocalDate.now(), "2026-12", entries);
        assertEquals(VoucherStatus.POSTED, voucher.getStatus());
    }
}
