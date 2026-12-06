package com.example.erp.domain.purchase;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository {

    void save(PurchaseOrder order);

    Optional<PurchaseOrder> find(String orderNo);

    List<PurchaseOrder> findBySupplier(String supplierId);

    long countDraft();
}
