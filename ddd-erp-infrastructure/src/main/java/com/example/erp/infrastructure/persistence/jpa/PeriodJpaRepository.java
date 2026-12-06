package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.PeriodPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PeriodJpaRepository extends JpaRepository<PeriodPO, String> {
}
