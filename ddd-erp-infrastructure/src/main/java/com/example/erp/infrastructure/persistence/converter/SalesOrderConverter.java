package com.example.erp.infrastructure.persistence.converter;

import com.example.erp.domain.sales.SalesOrder;
import com.example.erp.domain.sales.SalesOrderItem;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.po.SalesOrderItemPO;
import com.example.erp.infrastructure.persistence.po.SalesOrderPO;

import java.util.ArrayList;

/** 销售订单聚合 ↔ PO 转换器。 */
public final class SalesOrderConverter {

    private SalesOrderConverter() {
    }

    public static SalesOrderPO toPO(SalesOrder order) {
        SalesOrderPO po = new SalesOrderPO();
        po.setOrderNo(order.getId());
        copyScalars(order, po);
        po.setItems(new ArrayList<>(order.getItems().stream().map(i -> toItemPO(i, po)).toList()));
        return po;
    }

    public static void copy(SalesOrder source, SalesOrderPO target) {
        copyScalars(source, target);
        target.getItems().clear();
        target.getItems().addAll(source.getItems().stream().map(i -> toItemPO(i, target)).toList());
    }

    public static SalesOrder toAggregate(SalesOrderPO po) {
        SalesOrder order = SalesOrder.reconstitute(po.getOrderNo(), po.getCustomerId(),
                po.getWarehouseId(), po.getOrderDate(), po.getStatus(), po.getRemark());
        for (SalesOrderItemPO itemPO : po.getItems()) {
            order.restoreItem(SalesOrderItem.reconstitute(itemPO.getMaterialId(), itemPO.getMaterialName(),
                    itemPO.getQuantity(), Money.of(itemPO.getPrice()), itemPO.getTaxRate(),
                    itemPO.getShippedQuantity()));
        }
        return order;
    }

    private static void copyScalars(SalesOrder order, SalesOrderPO po) {
        po.setCustomerId(order.getCustomerId());
        po.setWarehouseId(order.getWarehouseId());
        po.setOrderDate(order.getOrderDate());
        po.setStatus(order.getStatus());
        po.setRemark(order.getRemark());
    }

    private static SalesOrderItemPO toItemPO(SalesOrderItem item, SalesOrderPO po) {
        SalesOrderItemPO itemPO = new SalesOrderItemPO();
        itemPO.setMaterialId(item.getId());
        itemPO.setMaterialName(item.getMaterialName());
        itemPO.setQuantity(item.getQuantity());
        itemPO.setPrice(item.getPrice().amount());
        itemPO.setTaxRate(item.getTaxRate());
        itemPO.setShippedQuantity(item.getShippedQuantity());
        itemPO.setOrder(po);
        return itemPO;
    }
}
