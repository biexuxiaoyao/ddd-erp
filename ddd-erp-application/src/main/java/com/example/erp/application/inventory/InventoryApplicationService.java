package com.example.erp.application.inventory;

import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryDomainService;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 库存应用服务：盘点调整、仓库调拨。 */
@Service
@RequiredArgsConstructor
public class InventoryApplicationService {

    private final InventoryRepository inventoryRepository;
    private final InventoryDomainService inventoryDomainService;

    @Transactional
    public void adjust(String materialId, String warehouseId, int quantityDiff, String reason) {
        Inventory inventory = load(materialId, warehouseId);
        inventory.adjust(quantityDiff, reason);
        inventoryRepository.save(inventory);
    }

    /** 调拨：领域服务保证跨仓库原子性。 */
    @Transactional
    public void transfer(String materialId, String fromWarehouse, String toWarehouse, int quantity) {
        inventoryDomainService.transfer(materialId, fromWarehouse, toWarehouse, quantity);
    }

    private Inventory load(String materialId, String warehouseId) {
        return inventoryRepository.find(materialId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "库存记录不存在: " + materialId + "@" + warehouseId));
    }
}
