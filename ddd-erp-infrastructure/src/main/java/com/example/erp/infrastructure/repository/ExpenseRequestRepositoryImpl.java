package com.example.erp.infrastructure.repository;

import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.expense.ExpenseRequestRepository;
import com.example.erp.infrastructure.persistence.converter.ExpenseRequestConverter;
import com.example.erp.infrastructure.persistence.jpa.ExpenseRequestJpaRepository;
import com.example.erp.infrastructure.persistence.po.ExpenseRequestPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ExpenseRequestRepositoryImpl implements ExpenseRequestRepository {

    private final ExpenseRequestJpaRepository jpa;

    @Override
    public void save(ExpenseRequest request) {
        ExpenseRequestPO po = jpa.findById(request.getId()).orElse(null);
        if (po == null) {
            jpa.save(ExpenseRequestConverter.toPO(request));
        } else {
            ExpenseRequestConverter.copy(request, po);
            jpa.save(po);
        }
    }

    @Override
    public Optional<ExpenseRequest> find(String requestNo) {
        return jpa.findById(requestNo).map(ExpenseRequestConverter::toAggregate);
    }

    @Override
    public List<ExpenseRequest> findByOrg(String orgId) {
        return jpa.findByOrgId(orgId).stream().map(ExpenseRequestConverter::toAggregate).toList();
    }
}
