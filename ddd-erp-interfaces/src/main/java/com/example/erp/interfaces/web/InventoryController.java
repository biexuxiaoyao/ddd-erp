package com.example.erp.interfaces.web;

import com.example.erp.application.inventory.InventoryApplicationService;
import com.example.erp.application.inventory.InventoryDTO;
import com.example.erp.application.inventory.InventoryQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 库存接口。 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryApplicationService inventoryApplicationService;
    private final InventoryQueryService inventoryQueryService;

    @GetMapping("/stock")
    public ApiResponse<InventoryDTO> stock(@RequestParam String materialId, @RequestParam String warehouseId) {
        return ApiResponse.ok(inventoryQueryService.getStock(materialId, warehouseId));
    }

    /** 盘点调整。 */
    @PostMapping("/adjust")
    public ApiResponse<Void> adjust(@RequestBody AdjustCommand command) {
        inventoryApplicationService.adjust(command.materialId(), command.warehouseId(),
                command.quantityDiff(), command.reason());
        return ApiResponse.ok(null);
    }

    /** 仓库调拨（跨聚合原子）。 */
    @PostMapping("/transfer")
    public ApiResponse<Void> transfer(@RequestBody TransferCommand command) {
        inventoryApplicationService.transfer(command.materialId(), command.fromWarehouse(),
                command.toWarehouse(), command.quantity());
        return ApiResponse.ok(null);
    }

    public record AdjustCommand(String materialId, String warehouseId, int quantityDiff, String reason) {
    }

    public record TransferCommand(String materialId, String fromWarehouse, String toWarehouse, int quantity) {
    }
}
