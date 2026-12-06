package com.example.erp.domain.inventory;

import com.example.erp.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 库存聚合与领域服务测试：预留/出库/盘点/调拨原子性。 */
class InventoryTest {

    @Test
    void 预留扣减可用量但不扣在库量() {
        Inventory inventory = Inventory.create("M1", "WH01", 100);
        inventory.reserve(30);
        assertEquals(100, inventory.getOnHand());
        assertEquals(30, inventory.getReserved());
        assertEquals(70, inventory.available());
    }

    @Test
    void 可用量不足时预留失败() {
        Inventory inventory = Inventory.create("M1", "WH01", 10);
        inventory.reserve(5);
        assertThrows(InsufficientStockException.class, () -> inventory.reserve(6));
    }

    @Test
    void 出库必须先预留() {
        Inventory inventory = Inventory.create("M1", "WH01", 100);
        assertThrows(com.example.erp.domain.shared.DomainException.class, () -> inventory.issue(10));
        inventory.reserve(10);
        inventory.issue(10);
        assertEquals(90, inventory.getOnHand());
        assertEquals(0, inventory.getReserved());
    }

    @Test
    void 盘点不能把库存调到低于已分配量() {
        Inventory inventory = Inventory.create("M1", "WH01", 100);
        inventory.reserve(50);
        assertThrows(com.example.erp.domain.shared.DomainException.class, () -> inventory.adjust(-60, "盘亏"));
        inventory.adjust(-40, "盘亏");
        assertEquals(60, inventory.getOnHand());
    }

    @Test
    void 领域服务保证调拨的原子性_先预检后执行() {
        FakeInventoryRepository repository = new FakeInventoryRepository();
        Inventory from = Inventory.create("M1", "WH01", 50);
        Inventory to = Inventory.create("M1", "WH02", 0);
        repository.save(from);
        repository.save(to);
        InventoryDomainService service = new InventoryDomainService(repository);
        assertThrows(InsufficientStockException.class, () -> service.transfer("M1", "WH01", "WH02", 60));
        assertEquals(50, repository.find("M1", "WH01").orElseThrow().getOnHand());
        service.transfer("M1", "WH01", "WH02", 30);
        assertEquals(20, repository.find("M1", "WH01").orElseThrow().getOnHand());
        assertEquals(30, repository.find("M1", "WH02").orElseThrow().getOnHand());
    }

    static class FakeInventoryRepository implements InventoryRepository {

        private final Map<String, Inventory> store = new HashMap<>();

        @Override
        public Optional<Inventory> find(String materialId, String warehouseId) {
            return Optional.ofNullable(store.get(materialId + "@" + warehouseId));
        }

        @Override
        public void save(Inventory inventory) {
            store.put(inventory.getId(), inventory);
        }
    }
}
