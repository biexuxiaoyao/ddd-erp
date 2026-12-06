package com.example.erp.domain.expense;

import java.util.List;
import java.util.Optional;

public interface ExpenseRequestRepository {

    void save(ExpenseRequest request);

    Optional<ExpenseRequest> find(String requestNo);

    List<ExpenseRequest> findByOrg(String orgId);
}
