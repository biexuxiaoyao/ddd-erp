package com.example.erp.domain.purchase;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/** 采购订单工厂：生成单号（演示用自增序号；生产应使用分布式 ID，见知识地图）。 */
public class PurchaseOrderFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public PurchaseOrder create(String supplierId, String warehouseId) {
        return new PurchaseOrder("PO-" + SEQ.incrementAndGet(), supplierId, warehouseId, LocalDate.now());
    }
}
