package com.example.erp.domain.inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * 库存领域服务：调拨 = 跨两个库存聚合的原子操作（先双向预检，再统一执行）。
 * 与"单个聚合自身的行为"不同，跨聚合的一致性规则放在领域服务。
 */
public class InventoryDomainService {

    private final InventoryRepository repository;

    public InventoryDomainService(InventoryRepository repository) {
        this.repository = repository;
    }

    /** 仓库间调拨（原子）：先确认双方可行性，再统一变更。 */
    public void transfer(String materialId, String fromWarehouse, String toWarehouse, int quantity) {
        if (fromWarehouse.equals(toWarehouse)) {
            throw new com.example.erp.domain.shared.DomainException("调出与调出仓库不能相同");
        }
        Inventory from = load(materialId, fromWarehouse);
        Inventory to = load(materialId, toWarehouse);
        if (from.getOnHand() - from.getReserved() < quantity) {
            throw new InsufficientStockException(materialId, from.available(), quantity);
        }
        from.transferOut(quantity);
        to.receive(quantity);
        repository.save(from);
        repository.save(to);
    }

    private Inventory load(String materialId, String warehouseId) {
        return repository.find(materialId, warehouseId)
                .orElseThrow(() -> new com.example.erp.domain.shared.ResourceNotFoundException(
                        "库存记录不存在: " + materialId + "@" + warehouseId));
    }
}
