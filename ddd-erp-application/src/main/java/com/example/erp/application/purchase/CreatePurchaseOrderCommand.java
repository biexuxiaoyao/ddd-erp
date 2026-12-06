package com.example.erp.application.purchase;

import java.math.BigDecimal;
import java.util.List;

/** 创建采购订单命令。 */
public record CreatePurchaseOrderCommand(String supplierId, String warehouseId,
                                         List<Item> items, String remark) {

    public record Item(String materialId, int quantity, String price, BigDecimal taxRate) {
    }
}
