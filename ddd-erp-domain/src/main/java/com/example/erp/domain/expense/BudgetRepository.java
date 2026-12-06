package com.example.erp.domain.expense;

import java.util.Optional;

public interface BudgetRepository {

    Optional<Budget> find(String orgId, String categoryCode, String period);

    void save(Budget budget);
}
