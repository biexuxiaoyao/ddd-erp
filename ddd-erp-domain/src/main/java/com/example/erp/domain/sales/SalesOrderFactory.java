package com.example.erp.domain.sales;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

/** 销售订单工厂。 */
public class SalesOrderFactory {

    private static final AtomicLong SEQ = new AtomicLong();

    public SalesOrder create(String customerId, String warehouseId) {
        return new SalesOrder("SO-" + SEQ.incrementAndGet(), customerId, warehouseId, LocalDate.now());
    }
}
