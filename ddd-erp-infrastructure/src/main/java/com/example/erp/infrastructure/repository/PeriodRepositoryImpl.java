package com.example.erp.infrastructure.repository;

import com.example.erp.domain.finance.Period;
import com.example.erp.domain.finance.PeriodRepository;
import com.example.erp.infrastructure.persistence.jpa.PeriodJpaRepository;
import com.example.erp.infrastructure.persistence.po.PeriodPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PeriodRepositoryImpl implements PeriodRepository {

    private final PeriodJpaRepository jpa;

    @Override
    public Optional<Period> find(String period) {
        return jpa.findById(period).map(po -> Period.reconstitute(po.getPeriod(), po.getStatus()));
    }

    @Override
    public void save(Period period) {
        PeriodPO po = jpa.findById(period.getPeriod()).orElseGet(PeriodPO::new);
        po.setPeriod(period.getPeriod());
        po.setStatus(period.getStatus());
        jpa.save(po);
    }
}
