package com.example.erp.domain.finance;

import com.example.erp.domain.shared.DomainException;

/** 会计期间已关闭——禁止在该期间入账。 */
public class PeriodClosedException extends DomainException {

    public PeriodClosedException(String period) {
        super("会计期间[" + period + "]已关闭，禁止入账");
    }
}
