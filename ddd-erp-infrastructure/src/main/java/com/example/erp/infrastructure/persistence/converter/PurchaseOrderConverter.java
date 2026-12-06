package com.example.erp.infrastructure.persistence.converter;

import com.example.erp.domain.purchase.PurchaseOrder;
import com.example.erp.domain.purchase.PurchaseOrderItem;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.po.PurchaseOrderItemPO;
import com.example.erp.infrastructure.persistence.po.PurchaseOrderPO;

import java.util.ArrayList;

/** 采购订单聚合 ↔ PO 转换器（收货数量可变 → 明细全量同步）。 */
public final class PurchaseOrderConverter {

    private PurchaseOrderConverter() {
    }

    public static PurchaseOrderPO toPO(PurchaseOrder order) {
        PurchaseOrderPO po = new PurchaseOrderPO();
        po.setOrderNo(order.getId());
        copyScalars(order, po);
        po.setItems(new ArrayList<>(order.getItems().stream().map(i -> toItemPO(i, po)).toList()));
        return po;
    }

    public static void copy(PurchaseOrder source, PurchaseOrderPO target) {
        copyScalars(source, target);
        target.getItems().clear();
        target.getItems().addAll(source.getItems().stream().map(i -> toItemPO(i, target)).toList());
    }

    public static PurchaseOrder toAggregate(PurchaseOrderPO po) {
        PurchaseOrder order = PurchaseOrder.reconstitute(po.getOrderNo(), po.getSupplierId(),
                po.getWarehouseId(), po.getOrderDate(), po.getStatus(), po.getRemark());
        for (PurchaseOrderItemPO itemPO : po.getItems()) {
            order.restoreItem(PurchaseOrderItem.reconstitute(itemPO.getMaterialId(), itemPO.getMaterialName(),
                    itemPO.getQuantity(), Money.of(itemPO.getPrice()), itemPO.getTaxRate(),
                    itemPO.getReceivedQuantity()));
        }
        return order;
    }

    private static void copyScalars(PurchaseOrder order, PurchaseOrderPO po) {
        po.setSupplierId(order.getSupplierId());
        po.setWarehouseId(order.getWarehouseId());
        po.setOrderDate(order.getOrderDate());
        po.setStatus(order.getStatus());
        po.setRemark(order.getRemark());
    }

    private static PurchaseOrderItemPO toItemPO(PurchaseOrderItem item, PurchaseOrderPO po) {
        PurchaseOrderItemPO itemPO = new PurchaseOrderItemPO();
        itemPO.setMaterialId(item.getId());
        itemPO.setMaterialName(item.getMaterialName());
        itemPO.setQuantity(item.getQuantity());
        itemPO.setPrice(item.getPrice().amount());
        itemPO.setTaxRate(item.getTaxRate());
        itemPO.setReceivedQuantity(item.getReceivedQuantity());
        itemPO.setOrder(po);
        return itemPO;
    }
}
