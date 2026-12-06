package com.example.erp.interfaces.web;

import com.example.erp.application.sales.CreateSalesOrderCommand;
import com.example.erp.application.sales.SalesOrderApplicationService;
import com.example.erp.application.sales.SalesOrderQueryService;
import com.example.erp.application.sales.ShipGoodsCommand;
import com.example.erp.application.sales.dto.SalesOrderDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 销售接口。 */
@RestController
@RequestMapping("/api/sales-orders")
@RequiredArgsConstructor
public class SalesController {

    private final SalesOrderApplicationService salesOrderApplicationService;
    private final SalesOrderQueryService salesOrderQueryService;

    @PostMapping
    public ApiResponse<String> create(@RequestBody CreateSalesOrderCommand command) {
        return ApiResponse.ok(salesOrderApplicationService.createOrder(command));
    }

    /** 确认订单：预留库存（不足则失败）。 */
    @PostMapping("/{orderNo}/confirm")
    public ApiResponse<Void> confirm(@PathVariable String orderNo) {
        salesOrderApplicationService.confirm(orderNo);
        return ApiResponse.ok(null);
    }

    /** 发货：库存出库 + 生成应收凭证。 */
    @PostMapping("/{orderNo}/ship")
    public ApiResponse<String> ship(@PathVariable String orderNo, @RequestBody ShipGoodsCommand command) {
        return ApiResponse.ok(salesOrderApplicationService.ship(orderNo, command));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<SalesOrderDTO> get(@PathVariable String orderNo) {
        return ApiResponse.ok(salesOrderQueryService.getOrder(orderNo));
    }
}
