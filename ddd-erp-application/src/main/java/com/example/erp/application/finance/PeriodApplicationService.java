package com.example.erp.application.finance;

import com.example.erp.domain.finance.Period;
import com.example.erp.domain.finance.PeriodRepository;
import com.example.erp.domain.finance.VoucherRepository;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.application.concurrence.DistributedLock;
import com.example.erp.application.integration.OutboxPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;

/**
 * 期间结账应用服务——【分布式锁】的真实业务场景：
 * 结账是全局重操作（校验草稿凭证、冻结期间），多会计同时结账必须串行化。
 * 锁粒度：period:close:{period}（只锁"这个期间"的结账，不影响其他期间操作）。
 */
@Service
@RequiredArgsConstructor
public class PeriodApplicationService {

    private final PeriodRepository periodRepository;
    private final VoucherRepository voucherRepository;
    private final DistributedLock distributedLock;
    private final OutboxPort outboxService;

    /** 结账（分布式锁串行化）：草稿凭证必须先处理完。 */
    @Transactional
    public void close(String period) {
        distributedLock.executeWithLock("period:close:" + period, Duration.ofSeconds(5), () -> {
            Period p = periodRepository.find(period)
                    .orElseThrow(() -> new ResourceNotFoundException("会计期间不存在: " + period));
            long draftCount = voucherRepository.countDraftByPeriod(period);
            if (draftCount > 0) {
                throw new DomainException("期间[" + period + "]还有" + draftCount + "张草稿凭证，不允许结账");
            }
            p.close();
            periodRepository.save(p);
            outboxService.append("erp.finance.period.closed", Map.of("period", period));
            return null;
        });
    }
}
