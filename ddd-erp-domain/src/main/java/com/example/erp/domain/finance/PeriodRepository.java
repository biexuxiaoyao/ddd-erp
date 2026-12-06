package com.example.erp.domain.finance;

import java.util.Optional;

public interface PeriodRepository {

    Optional<Period> find(String period);

    void save(Period period);
}
