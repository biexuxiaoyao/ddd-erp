package com.example.erp.infrastructure.repository;

import com.example.erp.domain.finance.Account;
import com.example.erp.domain.finance.AccountRepository;
import com.example.erp.infrastructure.persistence.jpa.AccountJpaRepository;
import com.example.erp.infrastructure.persistence.po.AccountPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AccountRepositoryImpl implements AccountRepository {

    private final AccountJpaRepository jpa;

    @Override
    public Optional<Account> find(String code) {
        return jpa.findById(code).map(po -> new Account(po.getCode(), po.getName(), po.getDirection()));
    }

    @Override
    public void save(Account account) {
        AccountPO po = jpa.findById(account.getCode()).orElseGet(AccountPO::new);
        po.setCode(account.getCode());
        po.setName(account.getName());
        po.setDirection(account.getDirection());
        jpa.save(po);
    }
}
