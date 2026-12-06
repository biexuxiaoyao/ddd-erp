package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.BudgetPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetJpaRepository extends JpaRepository<BudgetPO, String> {
}
