package com.example.erp.interfaces.web;

import com.example.erp.application.finance.memo.VoucherMemoAssistService;
import com.example.erp.domain.finance.memo.VoucherMemoSuggestion;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 凭证摘要 AI 建议接口（读路径，只读建议）。
 *
 * 接口只返回建议文本，不写库、不改凭证：
 * 会计确认后仍走原有记账流程，AI 对凭证没有写权限。
 */
@RestController
@RequestMapping("/api/ai/voucher-memos")
@RequiredArgsConstructor
public class AiVoucherMemoController {

    private final VoucherMemoAssistService voucherMemoAssistService;

    @PostMapping("/suggestions")
    public ApiResponse<VoucherMemoSuggestion> suggest(@RequestBody SuggestRequest request) {
        return ApiResponse.ok(voucherMemoAssistService.suggest(
                request.businessType(), request.accountNames(), request.summaryHint()));
    }

    public record SuggestRequest(String businessType, List<String> accountNames, String summaryHint) {
    }
}
