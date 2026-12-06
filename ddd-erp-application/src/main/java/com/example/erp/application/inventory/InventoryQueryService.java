package com.example.erp.application.inventory;

import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 库存查询服务。 */
@Service
@RequiredArgsConstructor
public class InventoryQueryService {

    private final InventoryRepository repository;

    @Transactional(readOnly = true)
    public InventoryDTO getStock(String materialId, String warehouseId) {
        Inventory inventory = repository.find(materialId, warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "库存记录不存在: " + materialId + "@" + warehouseId));
        return new InventoryDTO(inventory.getMaterialId(), inventory.getWarehouseId(),
                inventory.getOnHand(), inventory.getReserved(), inventory.available());
    }
}
