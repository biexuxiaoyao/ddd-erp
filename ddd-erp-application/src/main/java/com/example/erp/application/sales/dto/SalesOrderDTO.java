package com.example.erp.application.sales.dto;

import com.example.erp.domain.sales.SalesOrder;

import java.math.BigDecimal;
import java.util.List;

/** 销售订单查询结果。 */
public record SalesOrderDTO(String orderNo, String customerId, String warehouseId, String status,
                            String statusDesc, List<ItemDTO> items, String remark) {

    public record ItemDTO(String materialId, String materialName, int quantity, int shippedQuantity,
                          String price, BigDecimal taxRate, String netAmount, String taxAmount, String grossAmount) {
    }

    public static SalesOrderDTO from(SalesOrder order) {
        List<ItemDTO> items = order.getItems().stream().map(i -> new ItemDTO(
                i.getId(), i.getMaterialName(), i.getQuantity(), i.getShippedQuantity(),
                i.getPrice().toString(), i.getTaxRate(), i.netAmount().toString(),
                i.taxAmount().toString(), i.grossAmount().toString())).toList();
        return new SalesOrderDTO(order.getId(), order.getCustomerId(), order.getWarehouseId(),
                order.getStatus().name(), order.getStatus().getDescription(), items, order.getRemark());
    }
}
