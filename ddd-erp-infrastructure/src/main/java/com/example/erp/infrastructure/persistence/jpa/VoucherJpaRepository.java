package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.domain.finance.VoucherStatus;
import com.example.erp.infrastructure.persistence.po.VoucherPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoucherJpaRepository extends JpaRepository<VoucherPO, String> {

    Optional<VoucherPO> findByBizDocNo(String bizDocNo);

    List<VoucherPO> findByPeriod(String period);

    long countByPeriodAndStatus(String period, VoucherStatus status);
}
