package com.example.erp.infrastructure.repository;

import com.example.erp.domain.finance.LedgerEntry;
import com.example.erp.domain.finance.LedgerRepository;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.jpa.LedgerEntryJpaRepository;
import com.example.erp.infrastructure.persistence.po.LedgerEntryPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class LedgerRepositoryImpl implements LedgerRepository {

    private final LedgerEntryJpaRepository jpa;

    @Override
    public void append(LedgerEntry entry) {
        LedgerEntryPO po = new LedgerEntryPO();
        po.setPeriod(entry.getPeriod());
        po.setAccountCode(entry.getAccountCode());
        po.setDebit(entry.getDebit().amount());
        po.setCredit(entry.getCredit().amount());
        po.setVoucherNo(entry.getVoucherNo());
        po.setBizDocNo(entry.getBizDocNo());
        jpa.save(po);
    }

    @Override
    public List<LedgerEntry> findByPeriod(String period) {
        return jpa.findByPeriod(period).stream()
                .map(po -> LedgerEntry.reconstitute(po.getId(), po.getPeriod(), po.getAccountCode(),
                        Money.of(po.getDebit()), Money.of(po.getCredit()), po.getVoucherNo(), po.getBizDocNo()))
                .toList();
    }
}
