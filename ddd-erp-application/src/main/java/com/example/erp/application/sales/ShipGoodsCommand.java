package com.example.erp.application.sales;

/** 销售发货命令。 */
public record ShipGoodsCommand(String materialId, int quantity) {
}
