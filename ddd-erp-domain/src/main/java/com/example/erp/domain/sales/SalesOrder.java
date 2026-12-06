package com.example.erp.domain.sales;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.domain.sales.event.SalesOrderConfirmedEvent;
import com.example.erp.domain.sales.event.SalesShippedEvent;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 销售订单聚合根（进销存的"销"）。
 *
 * DDD 要点：发货行为只负责订单自身的守卫与状态，并发布携带价税快照的发货事件；
 * 库存分配/出库、应收凭证由应用层编排（聚合不直接依赖其他上下文）。
 */
@Getter
public class SalesOrder extends AggregateRoot<String> {

    private final String orderNo;
    private final String customerId;
    private final String warehouseId;
    private final LocalDate orderDate;
    private final List<SalesOrderItem> items = new ArrayList<>();
    private SalesOrderStatus status;
    private String remark;

    SalesOrder(String orderNo, String customerId, String warehouseId, LocalDate orderDate) {
        Objects.requireNonNull(orderNo, "订单号不能为空");
        Objects.requireNonNull(customerId, "客户不能为空");
        Objects.requireNonNull(warehouseId, "发货仓库不能为空");
        this.orderNo = orderNo;
        this.customerId = customerId;
        this.warehouseId = warehouseId;
        this.orderDate = orderDate;
        this.status = SalesOrderStatus.DRAFT;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static SalesOrder reconstitute(String orderNo, String customerId, String warehouseId,
                                          LocalDate orderDate, SalesOrderStatus status, String remark) {
        SalesOrder order = new SalesOrder(orderNo, customerId, warehouseId, orderDate);
        order.status = status;
        order.remark = remark;
        return order;
    }

    public void addItem(String materialId, String materialName, int quantity, Money price, BigDecimal taxRate) {
        if (status != SalesOrderStatus.DRAFT) {
            throw new DomainException("只有草稿状态可以修改订单明细");
        }
        if (items.stream().anyMatch(i -> i.getId().equals(materialId))) {
            throw new DomainException("同一物料不能重复添加明细: " + materialId);
        }
        items.add(new SalesOrderItem(materialId, materialName, quantity, price, taxRate));
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreItem(SalesOrderItem item) {
        this.items.add(item);
    }

    public void confirm() {
        if (status != SalesOrderStatus.DRAFT) {
            throw new DomainException("只有草稿状态可以确认");
        }
        if (items.isEmpty()) {
            throw new DomainException("销售订单至少要有一行明细");
        }
        this.status = SalesOrderStatus.CONFIRMED;
        List<SalesOrderConfirmedEvent.ItemLine> lines = items.stream()
                .map(i -> new SalesOrderConfirmedEvent.ItemLine(i.getId(), i.getQuantity()))
                .toList();
        registerEvent(new SalesOrderConfirmedEvent(orderNo, customerId, warehouseId, lines));
    }

    public void ship(String shipmentNo, String materialId, int quantity) {
        if (!status.canShip()) {
            throw new DomainException("当前状态[" + status.getDescription() + "]不允许发货");
        }
        SalesOrderItem item = items.stream()
                .filter(i -> i.getId().equals(materialId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("销售订单中不存在物料: " + materialId));
        item.ship(quantity);
        boolean allDone = items.stream().allMatch(SalesOrderItem::fullyShipped);
        this.status = allDone ? SalesOrderStatus.COMPLETED : SalesOrderStatus.PARTIAL_SHIPPED;
        Money net = item.getPrice().multiply(quantity);
        Money tax = new Money(net.amount().multiply(item.getTaxRate()));
        registerEvent(new SalesShippedEvent(orderNo, shipmentNo, warehouseId, customerId,
                materialId, item.getMaterialName(), quantity, net, tax));
    }

    @Override
    public String getId() {
        return orderNo;
    }
}
