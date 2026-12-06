package com.example.erp.domain.finance;

import java.util.Optional;

public interface AccountRepository {

    Optional<Account> find(String code);

    void save(Account account);
}
