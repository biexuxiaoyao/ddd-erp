package com.example.erp.application.sales;

import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.MaterialRepository;
import com.example.erp.domain.sales.SalesOrder;
import com.example.erp.domain.sales.SalesOrderFactory;
import com.example.erp.domain.sales.SalesOrderRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import com.example.erp.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 销售应用服务——"销"的用例编排：确认(预留库存事件) → 发货(出库+应收凭证事件)。 */
@Service
@RequiredArgsConstructor
public class SalesOrderApplicationService {

    private final SalesOrderRepository salesOrderRepository;
    private final SalesOrderFactory salesOrderFactory;
    private final MaterialRepository materialRepository;
    private final DomainEventPublisher domainEventPublisher;

    @Transactional
    public String createOrder(CreateSalesOrderCommand command) {
        SalesOrder order = salesOrderFactory.create(command.customerId(), command.warehouseId());
        for (CreateSalesOrderCommand.Item item : command.items()) {
            Material material = materialRepository.find(item.materialId())
                    .orElseThrow(() -> new ResourceNotFoundException("物料不存在: " + item.materialId()));
            order.addItem(material.getMaterialId(), material.getName(), item.quantity(),
                    Money.ofYuan(item.price()), item.taxRate());
        }
        salesOrderRepository.save(order);
        return order.getId();
    }

    /** 确认订单 → SalesOrderConfirmedEvent → 库存预留（不足则整单失败）。 */
    @Transactional
    public void confirm(String orderNo) {
        SalesOrder order = load(orderNo);
        order.confirm();
        salesOrderRepository.save(order);
        domainEventPublisher.publishAll(order.pullDomainEvents());
    }

    /** 发货 → SalesShippedEvent → 库存出库 + 应收凭证。 */
    @Transactional
    public String ship(String orderNo, ShipGoodsCommand command) {
        SalesOrder order = load(orderNo);
        String shipmentNo = "SH-" + System.currentTimeMillis();
        order.ship(shipmentNo, command.materialId(), command.quantity());
        salesOrderRepository.save(order);
        domainEventPublisher.publishAll(order.pullDomainEvents());
        return shipmentNo;
    }

    private SalesOrder load(String orderNo) {
        return salesOrderRepository.find(orderNo)
                .orElseThrow(() -> new ResourceNotFoundException("销售订单不存在: " + orderNo));
    }
}
