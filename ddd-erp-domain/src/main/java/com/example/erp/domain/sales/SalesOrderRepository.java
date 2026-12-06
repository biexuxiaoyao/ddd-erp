package com.example.erp.domain.sales;

import java.util.List;
import java.util.Optional;

public interface SalesOrderRepository {

    void save(SalesOrder order);

    Optional<SalesOrder> find(String orderNo);

    List<SalesOrder> findByCustomer(String customerId);
}
