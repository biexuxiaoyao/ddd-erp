package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.InventoryPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryJpaRepository extends JpaRepository<InventoryPO, String> {

    List<InventoryPO> findByWarehouseId(String warehouseId);
}
