package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.SalesOrderPO;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalesOrderJpaRepository extends JpaRepository<SalesOrderPO, String> {

    List<SalesOrderPO> findByCustomerId(String customerId);
}
