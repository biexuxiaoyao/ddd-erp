package com.example.erp.application.purchase;

import com.example.erp.application.purchase.dto.PurchaseOrderDTO;
import com.example.erp.domain.purchase.PurchaseOrder;
import com.example.erp.domain.purchase.PurchaseOrderRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 采购查询服务（CQRS 查询侧）。 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderQueryService {

    private final PurchaseOrderRepository repository;

    @Transactional(readOnly = true)
    public PurchaseOrderDTO getOrder(String orderNo) {
        PurchaseOrder order = repository.find(orderNo)
                .orElseThrow(() -> new ResourceNotFoundException("采购订单不存在: " + orderNo));
        return PurchaseOrderDTO.from(order);
    }
}
