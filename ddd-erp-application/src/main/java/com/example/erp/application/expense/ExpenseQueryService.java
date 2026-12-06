package com.example.erp.application.expense;

import com.example.erp.application.expense.dto.ExpenseRequestDTO;
import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.expense.ExpenseRequestRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 费用查询服务。 */
@Service
@RequiredArgsConstructor
public class ExpenseQueryService {

    private final ExpenseRequestRepository repository;

    @Transactional(readOnly = true)
    public ExpenseRequestDTO get(String requestNo) {
        ExpenseRequest request = repository.find(requestNo)
                .orElseThrow(() -> new ResourceNotFoundException("费用申请不存在: " + requestNo));
        return ExpenseRequestDTO.from(request);
    }
}
