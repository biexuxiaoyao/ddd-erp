package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.CustomerPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerJpaRepository extends JpaRepository<CustomerPO, String> {
}
