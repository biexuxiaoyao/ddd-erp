package com.example.erp.interfaces.web;

import com.example.erp.application.expense.CreateExpenseCommand;
import com.example.erp.application.expense.ExpenseApplicationService;
import com.example.erp.application.expense.ExpenseDecisionCommand;
import com.example.erp.application.expense.ExpenseQueryService;
import com.example.erp.application.expense.BudgetQueryService;
import com.example.erp.application.expense.dto.BudgetDTO;
import com.example.erp.application.expense.dto.ExpenseRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 费控接口。 */
@RestController
@RequestMapping("/api/expense")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseApplicationService expenseApplicationService;
    private final ExpenseQueryService expenseQueryService;
    private final BudgetQueryService budgetQueryService;

    @PostMapping("/requests")
    public ApiResponse<String> create(@RequestBody CreateExpenseCommand command) {
        return ApiResponse.ok(expenseApplicationService.create(command));
    }

    @PostMapping("/requests/{requestNo}/submit")
    public ApiResponse<Void> submit(@PathVariable String requestNo) {
        expenseApplicationService.submit(requestNo);
        return ApiResponse.ok(null);
    }

    /** 批准：占用预算（超预算 400 回滚）。 */
    @PostMapping("/requests/{requestNo}/approve")
    public ApiResponse<Void> approve(@PathVariable String requestNo, @RequestBody ExpenseDecisionCommand command) {
        expenseApplicationService.approve(requestNo, command);
        return ApiResponse.ok(null);
    }

    @PostMapping("/requests/{requestNo}/reject")
    public ApiResponse<Void> reject(@PathVariable String requestNo, @RequestBody ExpenseDecisionCommand command) {
        expenseApplicationService.reject(requestNo, command);
        return ApiResponse.ok(null);
    }

    /** 报销：银行打款(熔断/限流) + 预算消耗 + 生成凭证。 */
    @PostMapping("/requests/{requestNo}/reimburse")
    public ApiResponse<Void> reimburse(@PathVariable String requestNo) {
        expenseApplicationService.reimburse(requestNo);
        return ApiResponse.ok(null);
    }

    @GetMapping("/requests/{requestNo}")
    public ApiResponse<ExpenseRequestDTO> get(@PathVariable String requestNo) {
        return ApiResponse.ok(expenseQueryService.get(requestNo));
    }

    @GetMapping("/budgets")
    public ApiResponse<BudgetDTO> budget(@RequestParam String orgId, @RequestParam String categoryCode,
                                         @RequestParam String period) {
        return ApiResponse.ok(budgetQueryService.get(orgId, categoryCode, period));
    }
}
