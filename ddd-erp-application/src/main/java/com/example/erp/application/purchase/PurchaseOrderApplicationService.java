package com.example.erp.application.purchase;

import com.example.erp.application.purchase.dto.PurchaseOrderDTO;
import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.MaterialRepository;
import com.example.erp.domain.purchase.PurchaseOrder;
import com.example.erp.domain.purchase.PurchaseOrderFactory;
import com.example.erp.domain.purchase.PurchaseOrderRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import com.example.erp.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 采购应用服务——"进"的用例编排。
 * 收货后发出 PurchaseReceivedEvent，库存入库与凭证生成由事件监听器同事务完成。
 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderApplicationService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderFactory purchaseOrderFactory;
    private final MaterialRepository materialRepository;
    private final DomainEventPublisher domainEventPublisher;

    @Transactional
    public String createOrder(CreatePurchaseOrderCommand command) {
        PurchaseOrder order = purchaseOrderFactory.create(command.supplierId(), command.warehouseId());
        for (CreatePurchaseOrderCommand.Item item : command.items()) {
            Material material = materialRepository.find(item.materialId())
                    .orElseThrow(() -> new ResourceNotFoundException("物料不存在: " + item.materialId()));
            order.addItem(material.getMaterialId(), material.getName(), item.quantity(),
                    Money.ofYuan(item.price()), item.taxRate());
        }
        if (command.remark() != null) {
            order.changeRemark(command.remark());
        }
        purchaseOrderRepository.save(order);
        return order.getId();
    }

    @Transactional
    public void submit(String orderNo) {
        PurchaseOrder order = load(orderNo);
        order.submit();
        purchaseOrderRepository.save(order);
    }

    /** 收货：聚合守卫+状态流转 → 发事件（库存入库+凭证生成由监听器完成）。 */
    @Transactional
    public String receive(String orderNo, ReceiveGoodsCommand command) {
        PurchaseOrder order = load(orderNo);
        String receiptNo = "RC-" + System.currentTimeMillis();
        order.receive(receiptNo, command.materialId(), command.quantity());
        purchaseOrderRepository.save(order);
        domainEventPublisher.publishAll(order.pullDomainEvents());
        return receiptNo;
    }

    private PurchaseOrder load(String orderNo) {
        return purchaseOrderRepository.find(orderNo)
                .orElseThrow(() -> new ResourceNotFoundException("采购订单不存在: " + orderNo));
    }
}
