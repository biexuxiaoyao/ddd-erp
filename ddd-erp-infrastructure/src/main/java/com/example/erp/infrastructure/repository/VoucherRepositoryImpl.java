package com.example.erp.infrastructure.repository;

import com.example.erp.domain.finance.Voucher;
import com.example.erp.domain.finance.VoucherRepository;
import com.example.erp.domain.finance.VoucherStatus;
import com.example.erp.infrastructure.persistence.converter.VoucherConverter;
import com.example.erp.infrastructure.persistence.jpa.VoucherJpaRepository;
import com.example.erp.infrastructure.persistence.po.VoucherPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class VoucherRepositoryImpl implements VoucherRepository {

    private final VoucherJpaRepository jpa;

    @Override
    public void save(Voucher voucher) {
        VoucherPO po = jpa.findById(voucher.getId()).orElse(null);
        if (po == null) {
            jpa.save(VoucherConverter.toPO(voucher));
        } else {
            VoucherConverter.copy(voucher, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<Voucher> find(String voucherNo) {
        return jpa.findById(voucherNo).map(VoucherConverter::toAggregate);
    }

    @Override
    public Optional<Voucher> findByBizDocNo(String bizDocNo) {
        return jpa.findByBizDocNo(bizDocNo).map(VoucherConverter::toAggregate);
    }

    @Override
    public List<Voucher> findByPeriod(String period) {
        return jpa.findByPeriod(period).stream().map(VoucherConverter::toAggregate).toList();
    }

    @Override
    public long countDraftByPeriod(String period) {
        return jpa.countByPeriodAndStatus(period, VoucherStatus.DRAFT);
    }
}
