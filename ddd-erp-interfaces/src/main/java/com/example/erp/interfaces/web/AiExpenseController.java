package com.example.erp.interfaces.web;

import com.example.erp.application.expense.preview.ExpensePreReviewApplicationService;
import com.example.erp.application.expense.preview.dto.ExpensePreReviewDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 费用报销 AI 预审接口（写路径，人类决策）。
 *
 * 注意这里【没有】"根据预审自动批准报销"的接口：
 * AI 只产出风险提示，采纳/忽略都只是给预审报告打标记，
 * 报销审批仍走 /api/expense/requests/{requestNo}/approve 的人工流程。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiExpenseController {

    private final ExpensePreReviewApplicationService expensePreReviewApplicationService;

    /** 生成预审报告（返回报告ID，内容需再查询）。 */
    @PostMapping("/expenses/{expenseId}/pre-reviews")
    public ApiResponse<String> generate(@PathVariable String expenseId) {
        return ApiResponse.ok(expensePreReviewApplicationService.generate(expenseId));
    }

    /** 查看预审报告详情（财务工作台）。 */
    @GetMapping("/pre-reviews/{preReviewId}")
    public ApiResponse<ExpensePreReviewDTO> get(@PathVariable String preReviewId) {
        return ApiResponse.ok(expensePreReviewApplicationService.get(preReviewId));
    }

    /** 财务采纳预审建议：只改预审报告，不影响报销单状态。 */
    @PostMapping("/pre-reviews/{preReviewId}/accept")
    public ApiResponse<Void> accept(@PathVariable String preReviewId,
                                    @RequestBody ReviewRequest request) {
        expensePreReviewApplicationService.accept(preReviewId, request.reviewer(), request.comment());
        return ApiResponse.ok(null);
    }

    /** 财务忽略预审建议：必须记录原因。 */
    @PostMapping("/pre-reviews/{preReviewId}/dismiss")
    public ApiResponse<Void> dismiss(@PathVariable String preReviewId,
                                     @RequestBody DismissRequest request) {
        expensePreReviewApplicationService.dismiss(preReviewId, request.reviewer(), request.reason());
        return ApiResponse.ok(null);
    }

    public record ReviewRequest(String reviewer, String comment) {
    }

    public record DismissRequest(String reviewer, String reason) {
    }
}
