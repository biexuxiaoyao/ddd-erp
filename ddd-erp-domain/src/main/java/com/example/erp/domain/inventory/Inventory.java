package com.example.erp.domain.inventory;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;

/**
 * 库存聚合根（进销存的"存"）。
 *
 * DDD 要点：
 * 1. 标识 = (物料, 仓库)；不变量：onHand >= 0、reserved >= 0、onHand >= reserved；
 * 2. reserved（已分配未出库）是进销存的灵魂：销售确认即分配，出库才真正扣减；
 * 3. 所有变更方法自带守卫，配合"预检+执行"的领域服务保证跨物料原子性。
 */
public class Inventory extends AggregateRoot<String> {

    private final String materialId;
    private final String warehouseId;
    private int onHand;      // 在库量
    private int reserved;    // 已分配（被销售订单占用，尚未出库）

    Inventory(String materialId, String warehouseId, int onHand, int reserved) {
        if (materialId == null || warehouseId == null) {
            throw new DomainException("物料/仓库不能为空");
        }
        if (onHand < 0 || reserved < 0 || onHand < reserved) {
            throw new DomainException("库存数量非法: onHand=" + onHand + ", reserved=" + reserved);
        }
        this.materialId = materialId;
        this.warehouseId = warehouseId;
        this.onHand = onHand;
        this.reserved = reserved;
    }

    public static Inventory create(String materialId, String warehouseId, int onHand) {
        return new Inventory(materialId, warehouseId, onHand, 0);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Inventory reconstitute(String materialId, String warehouseId, int onHand, int reserved) {
        return new Inventory(materialId, warehouseId, onHand, reserved);
    }

    public int available() {
        return onHand - reserved;
    }

    /** 入库（采购收货/调拨入库/盘点盘盈）。 */
    public void receive(int quantity) {
        assertPositive(quantity);
        this.onHand += quantity;
    }

    /** 分配库存（销售确认）：只占用不扣减。幂等由调用方（订单行状态）保证。 */
    public void reserve(int quantity) {
        assertPositive(quantity);
        if (available() < quantity) {
            throw new InsufficientStockException(materialId, available(), quantity);
        }
        this.reserved += quantity;
    }

    /** 释放分配（销售取消/部分发货冲正）。 */
    public void releaseReserved(int quantity) {
        assertPositive(quantity);
        if (reserved < quantity) {
            throw new DomainException("释放分配量超过已分配量: reserved=" + reserved);
        }
        this.reserved -= quantity;
    }

    /** 出库（销售发货）：扣减在库量，同时要求已分配。 */
    public void issue(int quantity) {
        assertPositive(quantity);
        if (reserved < quantity) {
            throw new DomainException("出库量超过已分配量，请先分配库存");
        }
        this.reserved -= quantity;
        this.onHand -= quantity;
    }

    /** 包内可见：供领域服务调拨使用——在库量直接转移，不经过分配。 */
    void transferOut(int quantity) {
        assertPositive(quantity);
        if (onHand - reserved < quantity) {
            throw new InsufficientStockException(materialId, available(), quantity);
        }
        this.onHand -= quantity;
    }

    /** 盘点调整：直接修正账面数量（盘盈为正，盘亏为负）。 */
    public void adjust(int quantityDiff, String reason) {
        if (quantityDiff == 0) {
            throw new DomainException("盘点调整量不能为0");
        }
        if (onHand + quantityDiff < reserved) {
            throw new DomainException("盘点后数量不能低于已分配量");
        }
        this.onHand += quantityDiff;
    }

    private void assertPositive(int quantity) {
        if (quantity <= 0) {
            throw new DomainException("数量必须为正数: " + quantity);
        }
    }

    @Override
    public String getId() {
        return materialId + "@" + warehouseId;
    }

    public String getMaterialId() { return materialId; }
    public String getWarehouseId() { return warehouseId; }
    public int getOnHand() { return onHand; }
    public int getReserved() { return reserved; }
}
