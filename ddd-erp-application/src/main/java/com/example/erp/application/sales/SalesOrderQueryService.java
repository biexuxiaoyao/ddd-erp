package com.example.erp.application.sales;

import com.example.erp.application.sales.dto.SalesOrderDTO;
import com.example.erp.domain.sales.SalesOrder;
import com.example.erp.domain.sales.SalesOrderRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 销售查询服务（CQRS 查询侧）。 */
@Service
@RequiredArgsConstructor
public class SalesOrderQueryService {

    private final SalesOrderRepository repository;

    @Transactional(readOnly = true)
    public SalesOrderDTO getOrder(String orderNo) {
        SalesOrder order = repository.find(orderNo)
                .orElseThrow(() -> new ResourceNotFoundException("销售订单不存在: " + orderNo));
        return SalesOrderDTO.from(order);
    }
}
