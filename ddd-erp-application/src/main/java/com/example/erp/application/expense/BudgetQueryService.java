package com.example.erp.application.expense;

import com.example.erp.application.expense.dto.BudgetDTO;
import com.example.erp.domain.expense.Budget;
import com.example.erp.domain.expense.BudgetRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 预算查询服务。 */
@Service
@RequiredArgsConstructor
public class BudgetQueryService {

    private final BudgetRepository repository;

    @Transactional(readOnly = true)
    public BudgetDTO get(String orgId, String categoryCode, String period) {
        Budget budget = repository.find(orgId, categoryCode, period)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "预算不存在: " + orgId + "/" + categoryCode + "/" + period));
        return BudgetDTO.from(budget);
    }
}
