package com.example.erp.domain.sales.event;

import com.example.erp.domain.shared.event.AbstractDomainEvent;
import lombok.Getter;

import java.util.List;

/** 销售订单确认事件：库存上下文据此分配（预留）库存。 */
@Getter
public class SalesOrderConfirmedEvent extends AbstractDomainEvent {

    /** 明细行（跨上下文仅传原始标识+数量）。 */
    public record ItemLine(String materialId, int quantity) {
    }

    private final String orderNo;
    private final String customerId;
    private final String warehouseId;
    private final List<ItemLine> items;

    public SalesOrderConfirmedEvent(String orderNo, String customerId, String warehouseId, List<ItemLine> items) {
        this.orderNo = orderNo;
        this.customerId = customerId;
        this.warehouseId = warehouseId;
        this.items = List.copyOf(items);
    }
}
