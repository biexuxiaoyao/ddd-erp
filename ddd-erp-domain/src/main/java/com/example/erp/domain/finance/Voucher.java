package com.example.erp.domain.finance;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.domain.finance.event.VoucherPostedEvent;
import lombok.Getter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 凭证聚合根——业财一体化的核心。
 *
 * DDD 要点：
 * 1. 【不变量：借贷必平】∑借方 = ∑贷方，在工厂构造与任何变更时强制校验；
 * 2. 【不变量：过账后不可修改】状态机 DRAFT → POSTED 单向；
 * 3. 凭证必须归属会计期间，期间关闭后禁止入账（PeriodClosedException）；
 * 4. 业务单据号(bizDocNo)唯一——同一业务事件重复触发只会生成一张凭证（幂等）。
 */
@Getter
public class Voucher extends AggregateRoot<String> {

    private final String voucherNo;
    private final String bizType;
    private final String bizDocNo;
    private final LocalDate voucherDate;
    private final String period;
    private final List<VoucherEntry> entries = new ArrayList<>();
    private VoucherStatus status;

    Voucher(String voucherNo, String bizType, String bizDocNo, LocalDate voucherDate, String period) {
        Objects.requireNonNull(voucherNo, "凭证号不能为空");
        Objects.requireNonNull(bizDocNo, "业务单据号不能为空");
        Objects.requireNonNull(period, "会计期间不能为空");
        this.voucherNo = voucherNo;
        this.bizType = bizType;
        this.bizDocNo = bizDocNo;
        this.voucherDate = voucherDate;
        this.period = period;
        this.status = VoucherStatus.DRAFT;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Voucher reconstitute(String voucherNo, String bizType, String bizDocNo,
                                       LocalDate voucherDate, String period, VoucherStatus status) {
        Voucher voucher = new Voucher(voucherNo, bizType, bizDocNo, voucherDate, period);
        voucher.status = status;
        return voucher;
    }

    void addEntry(VoucherEntry entry) {
        throwIfPosted();
        entries.add(entry);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreEntry(VoucherEntry entry) {
        this.entries.add(entry);
    }

    public void post() {
        if (status == VoucherStatus.POSTED) {
            throw new DomainException("凭证[" + voucherNo + "]已过账，禁止重复过账");
        }
        if (entries.isEmpty()) {
            throw new DomainException("凭证不能没有分录");
        }
        assertBalanced();
        this.status = VoucherStatus.POSTED;
        registerEvent(new VoucherPostedEvent(voucherNo, bizType, bizDocNo, period, toEntrySnapshots()));
    }

    public Money totalDebit() {
        return entries.stream().map(VoucherEntry::getDebit).reduce(Money.zero(), Money::add);
    }

    public Money totalCredit() {
        return entries.stream().map(VoucherEntry::getCredit).reduce(Money.zero(), Money::add);
    }

    private void assertBalanced() {
        if (totalDebit().amount().compareTo(totalCredit().amount()) != 0) {
            throw new UnbalancedVoucherException(voucherNo, totalDebit().toString(), totalCredit().toString());
        }
    }

    private void throwIfPosted() {
        if (status == VoucherStatus.POSTED) {
            throw new DomainException("凭证[" + voucherNo + "]已过账，禁止修改");
        }
    }

    private List<VoucherEntry> toEntrySnapshots() {
        return List.copyOf(entries);
    }

    @Override
    public String getId() {
        return voucherNo;
    }
}
