package com.example.erp.infrastructure.persistence.jpa;

import com.example.erp.infrastructure.persistence.po.AccountPO;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountJpaRepository extends JpaRepository<AccountPO, String> {
}
