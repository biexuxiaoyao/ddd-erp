package com.example.erp.application.purchase;

/** 采购收货命令。 */
public record ReceiveGoodsCommand(String materialId, int quantity) {
}
