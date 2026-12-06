package com.example.erp.infrastructure.repository;

import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.infrastructure.persistence.jpa.InventoryJpaRepository;
import com.example.erp.infrastructure.persistence.po.InventoryPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class InventoryRepositoryImpl implements InventoryRepository {

    private final InventoryJpaRepository jpa;

    @Override
    public Optional<Inventory> find(String materialId, String warehouseId) {
        return jpa.findById(invKey(materialId, warehouseId))
                .map(po -> Inventory.reconstitute(po.getMaterialId(), po.getWarehouseId(),
                        po.getOnHand(), po.getReserved()));
    }

    @Override
    public void save(Inventory inventory) {
        InventoryPO po = jpa.findById(invKey(inventory.getMaterialId(), inventory.getWarehouseId()))
                .orElseGet(InventoryPO::new);
        po.setInvKey(invKey(inventory.getMaterialId(), inventory.getWarehouseId()));
        po.setMaterialId(inventory.getMaterialId());
        po.setWarehouseId(inventory.getWarehouseId());
        po.setOnHand(inventory.getOnHand());
        po.setReserved(inventory.getReserved());
        jpa.save(po);
    }

    private String invKey(String materialId, String warehouseId) {
        return materialId + "@" + warehouseId;
    }
}
