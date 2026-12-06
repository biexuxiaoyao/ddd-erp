package com.example.erp.domain.purchase.event;

import com.example.erp.domain.shared.event.AbstractDomainEvent;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

/**
 * 采购收货事件（业财联动的事实）：
 * 库存上下文订阅 → 入库；财务上下文订阅/编排 → 生成凭证（借:库存商品+进项税, 贷:应付暂估）。
 */
@Getter
public class PurchaseReceivedEvent extends AbstractDomainEvent {

    private final String orderNo;
    private final String receiptNo;
    private final String warehouseId;
    private final String supplierId;
    private final String materialId;
    private final String materialName;
    private final int quantity;
    private final Money netAmount;
    private final Money taxAmount;

    public PurchaseReceivedEvent(String orderNo, String receiptNo, String warehouseId, String supplierId,
                                 String materialId, String materialName, int quantity,
                                 Money netAmount, Money taxAmount) {
        this.orderNo = orderNo;
        this.receiptNo = receiptNo;
        this.warehouseId = warehouseId;
        this.supplierId = supplierId;
        this.materialId = materialId;
        this.materialName = materialName;
        this.quantity = quantity;
        this.netAmount = netAmount;
        this.taxAmount = taxAmount;
    }
}
