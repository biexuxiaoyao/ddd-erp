package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.ExpenseRequestPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRequestJpaRepository extends JpaRepository<ExpenseRequestPO, String> {

    List<ExpenseRequestPO> findByOrgId(String orgId);
}
