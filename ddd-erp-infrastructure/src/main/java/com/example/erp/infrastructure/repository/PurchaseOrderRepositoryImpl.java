package com.example.erp.infrastructure.repository;

import com.example.erp.domain.purchase.PurchaseOrder;
import com.example.erp.domain.purchase.PurchaseOrderRepository;
import com.example.erp.domain.purchase.PurchaseOrderStatus;
import com.example.erp.infrastructure.persistence.converter.PurchaseOrderConverter;
import com.example.erp.infrastructure.persistence.jpa.PurchaseOrderJpaRepository;
import com.example.erp.infrastructure.persistence.po.PurchaseOrderPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PurchaseOrderRepositoryImpl implements PurchaseOrderRepository {

    private final PurchaseOrderJpaRepository jpa;

    @Override
    public void save(PurchaseOrder order) {
        PurchaseOrderPO po = jpa.findById(order.getId()).orElse(null);
        if (po == null) {
            jpa.save(PurchaseOrderConverter.toPO(order));
        } else {
            PurchaseOrderConverter.copy(order, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<PurchaseOrder> find(String orderNo) {
        return jpa.findById(orderNo).map(PurchaseOrderConverter::toAggregate);
    }

    @Override
    public List<PurchaseOrder> findBySupplier(String supplierId) {
        return jpa.findBySupplierId(supplierId).stream().map(PurchaseOrderConverter::toAggregate).toList();
    }

    @Override
    public long countDraft() {
        return jpa.countByStatus(PurchaseOrderStatus.DRAFT);
    }
}
