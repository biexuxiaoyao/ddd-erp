package com.example.erp.application.purchase.dto;

import com.example.erp.domain.purchase.PurchaseOrder;

import java.math.BigDecimal;
import java.util.List;

/** 采购订单查询结果。 */
public record PurchaseOrderDTO(String orderNo, String supplierId, String warehouseId, String status,
                               String statusDesc, List<ItemDTO> items, String remark) {

    public record ItemDTO(String materialId, String materialName, int quantity, int receivedQuantity,
                          String price, BigDecimal taxRate, String netAmount, String taxAmount, String grossAmount) {
    }

    public static PurchaseOrderDTO from(PurchaseOrder order) {
        List<ItemDTO> items = order.getItems().stream().map(i -> new ItemDTO(
                i.getId(), i.getMaterialName(), i.getQuantity(), i.getReceivedQuantity(),
                i.getPrice().toString(), i.getTaxRate(), i.netAmount().toString(),
                i.taxAmount().toString(), i.grossAmount().toString())).toList();
        return new PurchaseOrderDTO(order.getId(), order.getSupplierId(), order.getWarehouseId(),
                order.getStatus().name(), order.getStatus().getDescription(), items, order.getRemark());
    }
}
