package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.SupplierPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierJpaRepository extends JpaRepository<SupplierPO, String> {
}
