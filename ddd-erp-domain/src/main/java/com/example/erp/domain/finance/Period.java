package com.example.erp.domain.finance;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;

import java.util.Objects;

/**
 * 会计期间聚合根（ERP 期末结账）。
 * 期间状态：OPEN → CLOSED（单向）；关闭后该期间禁止一切入账。
 * 并发安全：结账动作由应用层加分布式锁串行化（高并发组件示范）。
 */
public class Period extends AggregateRoot<String> {

    public enum Status { OPEN, CLOSED }

    private final String period;
    private Status status;

    Period(String period, Status status) {
        Objects.requireNonNull(period, "期间不能为空");
        if (!period.matches("\\d{4}-\\d{2}")) {
            throw new DomainException("期间格式应为 yyyy-MM: " + period);
        }
        this.period = period;
        this.status = status;
    }

    public static Period open(String period) {
        return new Period(period, Status.OPEN);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Period reconstitute(String period, Status status) {
        return new Period(period, status);
    }

    public void close() {
        if (status == Status.CLOSED) {
            throw new DomainException("期间[" + period + "]已关闭，不可重复关闭");
        }
        this.status = Status.CLOSED;
    }

    public void assertOpen() {
        if (status == Status.CLOSED) {
            throw new PeriodClosedException(period);
        }
    }

    @Override
    public String getId() {
        return period;
    }

    public String getPeriod() { return period; }
    public Status getStatus() { return status; }
}
