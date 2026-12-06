package com.example.erp.application.inventory;

import com.example.erp.domain.inventory.Inventory;
import com.example.erp.domain.inventory.InventoryRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.sales.event.SalesOrderConfirmedEvent;
import com.example.erp.domain.sales.event.SalesShippedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 销售事件 → 库存响应：
 * 确认订单 → 预留（防超卖占位）；发货 → 出库扣减（必须已预留）。
 */
@Component
@RequiredArgsConstructor
public class SalesInventoryHandler {

    private final InventoryRepository inventoryRepository;

    @EventListener
    @Transactional
    public void onConfirmed(SalesOrderConfirmedEvent event) {
        for (SalesOrderConfirmedEvent.ItemLine line : event.getItems()) {
            Inventory inventory = inventoryRepository.find(line.materialId(), event.getWarehouseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "库存记录不存在: " + line.materialId() + "@" + event.getWarehouseId()));
            inventory.reserve(line.quantity());
            inventoryRepository.save(inventory);
        }
    }

    @EventListener
    @Transactional
    public void onShipped(SalesShippedEvent event) {
        Inventory inventory = inventoryRepository.find(event.getMaterialId(), event.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "库存记录不存在: " + event.getMaterialId() + "@" + event.getWarehouseId()));
        inventory.issue(event.getQuantity());
        inventoryRepository.save(inventory);
    }
}
