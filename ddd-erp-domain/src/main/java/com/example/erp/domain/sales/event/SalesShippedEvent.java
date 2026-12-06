package com.example.erp.domain.sales.event;

import com.example.erp.domain.shared.event.AbstractDomainEvent;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/** 销售发货事件：库存出库 + 生成应收凭证（借:应收账款, 贷:收入+销项税）。 */
@Getter
public class SalesShippedEvent extends AbstractDomainEvent {

    private final String orderNo;
    private final String shipmentNo;
    private final String warehouseId;
    private final String customerId;
    private final String materialId;
    private final String materialName;
    private final int quantity;
    private final Money netAmount;
    private final Money taxAmount;

    public SalesShippedEvent(String orderNo, String shipmentNo, String warehouseId, String customerId,
                             String materialId, String materialName, int quantity,
                             Money netAmount, Money taxAmount) {
        this.orderNo = orderNo;
        this.shipmentNo = shipmentNo;
        this.warehouseId = warehouseId;
        this.customerId = customerId;
        this.materialId = materialId;
        this.materialName = materialName;
        this.quantity = quantity;
        this.netAmount = netAmount;
        this.taxAmount = taxAmount;
    }
}
