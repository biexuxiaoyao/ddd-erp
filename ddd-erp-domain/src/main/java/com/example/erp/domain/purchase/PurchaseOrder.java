package com.example.erp.domain.purchase;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.domain.purchase.event.PurchaseReceivedEvent;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 采购订单聚合根（进销存的"进"）。
 *
 * DDD 要点：
 * 1. 状态机：DRAFT → SUBMITTED → (PARTIAL_RECEIVED) → COMPLETED；
 * 2. 收货行为封装"超收守卫 + 状态流转 + 领域事件"；
 * 3. 收货事件携带本次收货的【价税金额快照】——财务上下文据此生成凭证（业财联动的起点）；
 * 4. 聚合只发布事实，不直接调用库存/财务——编排交给应用层。
 */
@Getter
public class PurchaseOrder extends AggregateRoot<String> {

    private final String orderNo;
    private final String supplierId;
    private final String warehouseId;
    private final LocalDate orderDate;
    private final List<PurchaseOrderItem> items = new ArrayList<>();
    private PurchaseOrderStatus status;
    private String remark;

    PurchaseOrder(String orderNo, String supplierId, String warehouseId, LocalDate orderDate) {
        Objects.requireNonNull(orderNo, "订单号不能为空");
        Objects.requireNonNull(supplierId, "供应商不能为空");
        Objects.requireNonNull(warehouseId, "收货仓库不能为空");
        this.orderNo = orderNo;
        this.supplierId = supplierId;
        this.warehouseId = warehouseId;
        this.orderDate = orderDate;
        this.status = PurchaseOrderStatus.DRAFT;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static PurchaseOrder reconstitute(String orderNo, String supplierId, String warehouseId,
                                             LocalDate orderDate, PurchaseOrderStatus status, String remark) {
        PurchaseOrder order = new PurchaseOrder(orderNo, supplierId, warehouseId, orderDate);
        order.status = status;
        order.remark = remark;
        return order;
    }

    /** 添加明细（仅草稿可改）。 */
    public void addItem(String materialId, String materialName, int quantity, Money price, BigDecimal taxRate) {
        throwIfNotDraft();
        if (items.stream().anyMatch(i -> i.getId().equals(materialId))) {
            throw new DomainException("同一物料不能重复添加明细，请合并数量: " + materialId);
        }
        items.add(new PurchaseOrderItem(materialId, materialName, quantity, price, taxRate));
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreItem(PurchaseOrderItem item) {
        this.items.add(item);
    }

    private void throwIfNotDraft() {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new DomainException("只有草稿状态可以修改订单明细");
        }
    }

    /** 修改备注（仅草稿）。 */
    public void changeRemark(String remark) {
        throwIfNotDraft();
        this.remark = remark;
    }

    public void submit() {
        if (status != PurchaseOrderStatus.DRAFT) {
            throw new DomainException("只有草稿状态可以提交");
        }
        if (items.isEmpty()) {
            throw new DomainException("采购订单至少要有一行明细");
        }
        this.status = PurchaseOrderStatus.SUBMITTED;
    }

    /**
     * 收货：守卫（不可超收）→ 更新数量 → 状态流转 → 发布收货事件（携带价税快照）。
     */
    public void receive(String receiptNo, String materialId, int quantity) {
        if (!status.canReceive()) {
            throw new DomainException("当前状态[" + status.getDescription() + "]不允许收货");
        }
        PurchaseOrderItem item = items.stream()
                .filter(i -> i.getId().equals(materialId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("采购订单中不存在物料: " + materialId));
        item.receive(quantity);
        boolean allDone = items.stream().allMatch(PurchaseOrderItem::fullyReceived);
        this.status = allDone ? PurchaseOrderStatus.COMPLETED : PurchaseOrderStatus.PARTIAL_RECEIVED;
        Money net = item.getPrice().multiply(quantity);
        Money tax = new Money(net.amount().multiply(item.getTaxRate()));
        registerEvent(new PurchaseReceivedEvent(orderNo, receiptNo, warehouseId, supplierId,
                materialId, item.getMaterialName(), quantity, net, tax));
    }

    @Override
    public String getId() {
        return orderNo;
    }
}
