package com.example.erp.domain.finance;

import java.util.List;

public interface LedgerRepository {

    void append(LedgerEntry entry);

    List<LedgerEntry> findByPeriod(String period);
}
