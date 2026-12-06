package com.example.erp.domain.finance;

/**
 * 总账领域服务：凭证过账 → 登记总账发生额。
 * 这是"业财一体化"的关键一步：业务事件最终沉淀为财务语言（科目发生额）。
 * 同一事务内完成（财务强一致）；跨系统同步走本地消息表（见 OutboxRelay）。
 */
public class LedgerService {

    private final LedgerRepository ledgerRepository;
    private final AccountRepository accountRepository;

    public LedgerService(LedgerRepository ledgerRepository, AccountRepository accountRepository) {
        this.ledgerRepository = ledgerRepository;
        this.accountRepository = accountRepository;
    }

    public void apply(Voucher voucher) {
        if (voucher.getStatus() != VoucherStatus.POSTED) {
            throw new com.example.erp.domain.shared.DomainException("只有已过账凭证才能登记总账");
        }
        for (VoucherEntry entry : voucher.getEntries()) {
            accountRepository.find(entry.getAccountCode())
                    .orElseThrow(() -> new com.example.erp.domain.shared.ResourceNotFoundException(
                            "会计科目不存在: " + entry.getAccountCode()));
            ledgerRepository.append(LedgerEntry.create(voucher.getPeriod(), entry.getAccountCode(),
                    entry.getDebit(), entry.getCredit(), voucher.getId(), voucher.getBizDocNo()));
        }
    }
}
