package com.example.erp.application.inventory;

import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.purchase.event.PurchaseReceivedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 采购收货 → 库存入库（库存上下文对业务事件的响应）。 */
@Component
@RequiredArgsConstructor
public class PurchaseInventoryHandler {

    private final InventoryRepository inventoryRepository;

    @EventListener
    @Transactional
    public void on(PurchaseReceivedEvent event) {
        Inventory inventory = inventoryRepository.find(event.getMaterialId(), event.getWarehouseId())
                .orElseGet(() -> Inventory.create(event.getMaterialId(), event.getWarehouseId(), 0));
        inventory.receive(event.getQuantity());
        inventoryRepository.save(inventory);
    }
}
