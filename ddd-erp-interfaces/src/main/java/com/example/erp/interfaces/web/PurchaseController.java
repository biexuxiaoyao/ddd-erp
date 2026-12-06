package com.example.erp.interfaces.web;

import com.example.erp.application.purchase.CreatePurchaseOrderCommand;
import com.example.erp.application.purchase.PurchaseOrderApplicationService;
import com.example.erp.application.purchase.PurchaseOrderQueryService;
import com.example.erp.application.purchase.ReceiveGoodsCommand;
import com.example.erp.application.purchase.dto.PurchaseOrderDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 采购接口。 */
@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseOrderApplicationService purchaseOrderApplicationService;
    private final PurchaseOrderQueryService purchaseOrderQueryService;

    @PostMapping
    public ApiResponse<String> create(@RequestBody CreatePurchaseOrderCommand command) {
        return ApiResponse.ok(purchaseOrderApplicationService.createOrder(command));
    }

    @PostMapping("/{orderNo}/submit")
    public ApiResponse<Void> submit(@PathVariable String orderNo) {
        purchaseOrderApplicationService.submit(orderNo);
        return ApiResponse.ok(null);
    }

    /** 收货：库存入库 + 生成采购凭证（业财联动）。 */
    @PostMapping("/{orderNo}/receive")
    public ApiResponse<String> receive(@PathVariable String orderNo, @RequestBody ReceiveGoodsCommand command) {
        return ApiResponse.ok(purchaseOrderApplicationService.receive(orderNo, command));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<PurchaseOrderDTO> get(@PathVariable String orderNo) {
        return ApiResponse.ok(purchaseOrderQueryService.getOrder(orderNo));
    }
}
