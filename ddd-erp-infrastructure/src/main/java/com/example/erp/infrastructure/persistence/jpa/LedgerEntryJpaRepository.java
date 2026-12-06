package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.LedgerEntryPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntryPO, Long> {

    List<LedgerEntryPO> findByPeriod(String period);
}
