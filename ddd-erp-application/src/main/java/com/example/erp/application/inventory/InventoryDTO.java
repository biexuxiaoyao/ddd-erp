package com.example.erp.application.inventory;

/** 库存查询结果。 */
public record InventoryDTO(String materialId, String warehouseId,
                           int onHand, int reserved, int available) {
}
