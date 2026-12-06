package com.example.erp.domain.inventory;

import java.util.Optional;

public interface InventoryRepository {

    Optional<Inventory> find(String materialId, String warehouseId);

    void save(Inventory inventory);
}
