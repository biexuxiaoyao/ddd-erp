package com.example.erp.interfaces.web;

import com.example.erp.application.finance.LedgerBalanceQueryService;
import com.example.erp.application.finance.TrialBalanceDTO;
import com.example.erp.application.finance.VoucherDTO;
import com.example.erp.application.finance.VoucherQueryService;
import com.example.erp.application.finance.PeriodApplicationService;
import com.example.erp.application.integration.OutboxEntryDTO;
import com.example.erp.application.integration.OutboxPort;
import com.example.erp.application.concurrence.RateLimiter;
import com.example.erp.application.concurrence.RateLimitRejectedException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 财务接口：凭证/试算平衡表/期间结账/本地消息表观测。 */
@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {

    private final VoucherQueryService voucherQueryService;
    private final LedgerBalanceQueryService ledgerBalanceQueryService;
    private final PeriodApplicationService periodApplicationService;
    private final OutboxPort outboxQueryPort;
    private final RateLimiter reportRateLimiter;

    @GetMapping("/vouchers/{voucherNo}")
    public ApiResponse<VoucherDTO> voucher(@PathVariable String voucherNo) {
        return ApiResponse.ok(voucherQueryService.getVoucher(voucherNo));
    }

    @GetMapping("/vouchers/by-biz-doc/{bizDocNo}")
    public ApiResponse<VoucherDTO> voucherByBizDoc(@PathVariable String bizDocNo) {
        return ApiResponse.ok(voucherQueryService.findByBizDocNo(bizDocNo));
    }

    /** 试算平衡表（缓存三问题治理示范：singleflight + TTL抖动）。 */
    @GetMapping("/trial-balance")
    public ApiResponse<List<TrialBalanceDTO>> trialBalance(@RequestParam String period) {
        return ApiResponse.ok(ledgerBalanceQueryService.trialBalance(period));
    }

    /**
     * 报表导出——【限流】示范：令牌桶保护重资源接口，超限返回 429。
     * 连续快速调用本接口可观察限流触发。
     */
    @GetMapping("/export/trial-balance")
    public ApiResponse<List<TrialBalanceDTO>> exportTrialBalance(@RequestParam String period) {
        if (!reportRateLimiter.tryAcquire("export:trial-balance", 1)) {
            throw new RateLimitRejectedException("export:trial-balance");
        }
        return ApiResponse.ok(ledgerBalanceQueryService.trialBalance(period));
    }

    /** 期末结账（分布式锁串行化 + 草稿凭证校验）。 */
    @PostMapping("/periods/{period}/close")
    public ApiResponse<Void> closePeriod(@PathVariable String period) {
        periodApplicationService.close(period);
        return ApiResponse.ok(null);
    }

    /** 本地消息表观测：查看集成事件投递状态（NEW/SENT/DEAD）。 */
    @GetMapping("/outbox")
    public ApiResponse<List<OutboxEntryDTO>> outbox(@RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.ok(outboxQueryPort.recent(limit));
    }
}
