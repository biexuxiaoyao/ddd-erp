package com.example.erp.infrastructure.repository;

import com.example.erp.domain.expense.Budget;
import com.example.erp.domain.expense.BudgetRepository;
import com.example.erp.infrastructure.persistence.converter.BudgetConverter;
import com.example.erp.infrastructure.persistence.jpa.BudgetJpaRepository;
import com.example.erp.infrastructure.persistence.po.BudgetPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class BudgetRepositoryImpl implements BudgetRepository {

    private final BudgetJpaRepository jpa;

    @Override
    public Optional<Budget> find(String orgId, String categoryCode, String period) {
        return jpa.findById(budgetKey(orgId, categoryCode, period)).map(BudgetConverter::toAggregate);
    }

    @Override
    public void save(Budget budget) {
        BudgetPO po = jpa.findById(budget.getId()).orElse(null);
        if (po == null) {
            jpa.save(BudgetConverter.toPO(budget));
        } else {
            BudgetConverter.copy(budget, po);
            jpa.save(po);
        }
    }

    private String budgetKey(String orgId, String categoryCode, String period) {
        return orgId + "/" + categoryCode + "/" + period;
    }
}
