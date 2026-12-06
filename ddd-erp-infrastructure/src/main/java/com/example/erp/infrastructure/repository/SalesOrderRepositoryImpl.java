package com.example.erp.infrastructure.repository;

import com.example.erp.domain.sales.SalesOrder;
import com.example.erp.domain.sales.SalesOrderRepository;
import com.example.erp.infrastructure.persistence.converter.SalesOrderConverter;
import com.example.erp.infrastructure.persistence.jpa.SalesOrderJpaRepository;
import com.example.erp.infrastructure.persistence.po.SalesOrderPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SalesOrderRepositoryImpl implements SalesOrderRepository {

    private final SalesOrderJpaRepository jpa;

    @Override
    public void save(SalesOrder order) {
        SalesOrderPO po = jpa.findById(order.getId()).orElse(null);
        if (po == null) {
            jpa.save(SalesOrderConverter.toPO(order));
        } else {
            SalesOrderConverter.copy(order, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<SalesOrder> find(String orderNo) {
        return jpa.findById(orderNo).map(SalesOrderConverter::toAggregate);
    }

    @Override
    public List<SalesOrder> findByCustomer(String customerId) {
        return jpa.findByCustomerId(customerId).stream().map(SalesOrderConverter::toAggregate).toList();
    }
}
