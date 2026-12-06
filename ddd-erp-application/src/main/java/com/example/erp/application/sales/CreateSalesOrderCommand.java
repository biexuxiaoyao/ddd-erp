package com.example.erp.application.sales;

import java.math.BigDecimal;
import java.util.List;

/** 创建销售订单命令。 */
public record CreateSalesOrderCommand(String customerId, String warehouseId,
                                      List<Item> items, String remark) {

    public record Item(String materialId, int quantity, String price, BigDecimal taxRate) {
    }
}
