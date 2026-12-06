package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.MaterialPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialJpaRepository extends JpaRepository<MaterialPO, String> {
}
