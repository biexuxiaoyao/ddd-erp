package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.PurchaseOrderPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseOrderJpaRepository extends JpaRepository<PurchaseOrderPO, String> {

    List<PurchaseOrderPO> findBySupplierId(String supplierId);

    long countByStatus(com.example.erp.domain.purchase.PurchaseOrderStatus status);
}
