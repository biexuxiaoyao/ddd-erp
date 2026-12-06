package com.example.erp.infrastructure.acl;

import com.example.erp.application.concurrence.RateLimitRejectedException;
import com.example.erp.application.concurrence.RateLimiter;
import com.example.erp.domain.expense.BankTransferPort;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.infrastructure.concurrence.breaker.CircuitBreaker;
import com.example.erp.application.concurrence.RateLimiter;
import com.example.erp.application.concurrence.RateLimitRejectedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 银行网关防腐层（模拟银企直连）——高并发组件的真实业务落点：
 * 1. 【限流】银企直连通道有 QPS 配额，超出即拒绝（令牌桶）；
 * 2. 【熔断】银行接口连续 3 次失败自动熔断 30 秒，期间快速失败，
 *    避免线程堆积拖垮报销服务；冷却后半开探测恢复；
 * 3. 【降级建议】熔断期报销可转"人工线下打款"队列（文档中的降级策略）。
 * erp.demo.bank.fail=true 可模拟银行接口故障，观察熔断行为。
 */
@Slf4j
@Component
public class MockBankGateway implements BankTransferPort {

    private final CircuitBreaker circuitBreaker = new CircuitBreaker("bank-gateway", 3, Duration.ofSeconds(30));
    private final RateLimiter rateLimiter = new com.example.erp.infrastructure.concurrence.ratelimit.TokenBucketRateLimiter(5, 1);
    private final boolean simulateFailure;
    private final AtomicInteger callCount = new AtomicInteger();

    public MockBankGateway(@Value("${erp.demo.bank.fail:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public BankTransferResult transfer(BankTransferRequest request) {
        // 限流：通道配额保护（拒绝时抛 RateLimitRejectedException → 429）
        if (!rateLimiter.tryAcquire("bank-transfer", 1)) {
            throw new RateLimitRejectedException("bank-transfer");
        }
        // 熔断：包裹真实调用
        return circuitBreaker.execute(() -> {
            callCount.incrementAndGet();
            if (simulateFailure) {
                throw new DomainException("银行接口超时（模拟故障）");
            }
            String txnNo = "BANK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            log.info("银行转账成功 requestNo={} amount={} txnNo={}", request.requestNo(), request.amount(), txnNo);
            return new BankTransferResult(true, txnNo, "成功");
        });
    }

    public CircuitBreaker getBreaker() {
        return circuitBreaker;
    }
}
