package com.example.erp.domain.finance;

import java.util.List;
import java.util.Optional;

public interface VoucherRepository {

    void save(Voucher voucher);

    Optional<Voucher> find(String voucherNo);

    Optional<Voucher> findByBizDocNo(String bizDocNo);

    List<Voucher> findByPeriod(String period);

    long countDraftByPeriod(String period);
}
