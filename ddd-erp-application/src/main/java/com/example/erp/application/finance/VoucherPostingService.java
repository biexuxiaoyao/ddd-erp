package com.example.erp.application.finance;

import com.example.erp.domain.expense.event.ExpenseReimbursedEvent;
import com.example.erp.domain.finance.Account;
import com.example.erp.domain.finance.AccountRepository;
import com.example.erp.domain.finance.Period;
import com.example.erp.domain.finance.PeriodRepository;
import com.example.erp.domain.finance.Voucher;
import com.example.erp.domain.finance.VoucherFactory;
import com.example.erp.domain.finance.VoucherRepository;
import com.example.erp.domain.finance.LedgerService;
import com.example.erp.domain.purchase.event.PurchaseReceivedEvent;
import com.example.erp.domain.sales.event.SalesShippedEvent;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import com.example.erp.application.concurrence.DoubleDeleteExecutor;
import com.example.erp.application.concurrence.IdempotentGuard;
import com.example.erp.application.integration.OutboxPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 凭证过账服务——业财一体化的枢纽（应用服务）。
 *
 * 一次过账 = 幂等检查 + 期间守卫 + 凭证创建(借贷平衡) + 总账登记
 *            + 科目余额缓存【延迟双删】 + 本地消息表(集成事件) + 领域事件发布。
 * 全部在同一个本地事务内完成：业务成功 ⇔ 财务成功。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherPostingService {

    private final VoucherRepository voucherRepository;
    private final VoucherFactory voucherFactory;
    private final AccountRepository accountRepository;
    private final PeriodRepository periodRepository;
    private final LedgerService ledgerService;
    private final IdempotentGuard idempotentGuard;
    private final DoubleDeleteExecutor doubleDeleteExecutor;
    private final OutboxPort outboxService;
    private final DomainEventPublisher domainEventPublisher;

    /** 采购收货凭证：借 库存商品(净额) + 应交税费-进项税额(税额)，贷 应付账款(价税合计)。 */
    @Transactional
    public String postPurchaseReceipt(PurchaseReceivedEvent event) {
        String idempotentKey = "voucher:purchase:" + event.getReceiptNo();
        if (!idempotentGuard.tryBegin(idempotentKey)) {
            log.info("重复的收货凭证请求，幂等拦截: {}", event.getReceiptNo());
            return findExistingVoucherNo("PURCHASE_RECEIVE", event.getReceiptNo());
        }
        try {
            Voucher voucher = voucherFactory.create("PURCHASE_RECEIVE", event.getReceiptNo(),
                    LocalDate.now(), periodOf(LocalDate.now()), List.of(
                            entry("1405", "库存商品", event.getNetAmount(), null, null, null,
                                    "采购入库 " + event.getMaterialName()),
                            entry("222101", "应交税费-进项税额", event.getTaxAmount(), null, null, null, "进项税"),
                            entry("2202", "应付账款", null, event.getNetAmount().add(event.getTaxAmount()),
                                    "SUPPLIER", event.getSupplierId(), "应付 " + event.getSupplierId())));
            return saveAndApply(idempotentKey, voucher);
        } catch (RuntimeException e) {
            idempotentGuard.fail(idempotentKey);
            throw e;
        }
    }

    /** 销售发货凭证：借 应收账款(价税合计)，贷 主营业务收入(净额) + 应交税费-销项税额(税额)。 */
    @Transactional
    public String postSalesShipment(SalesShippedEvent event) {
        String idempotentKey = "voucher:sales:" + event.getShipmentNo();
        if (!idempotentGuard.tryBegin(idempotentKey)) {
            log.info("重复的发货凭证请求，幂等拦截: {}", event.getShipmentNo());
            return findExistingVoucherNo("SALES_SHIP", event.getShipmentNo());
        }
        try {
            Voucher voucher = voucherFactory.create("SALES_SHIP", event.getShipmentNo(),
                    LocalDate.now(), periodOf(LocalDate.now()), List.of(
                            entry("1122", "应收账款", event.getNetAmount().add(event.getTaxAmount()), null,
                                    "CUSTOMER", event.getCustomerId(), "应收 " + event.getCustomerId()),
                            entry("6001", "主营业务收入", null, event.getNetAmount(), null, null,
                                    "销售 " + event.getMaterialName()),
                            entry("222102", "应交税费-销项税额", null, event.getTaxAmount(), null, null, "销项税")));
            return saveAndApply(idempotentKey, voucher);
        } catch (RuntimeException e) {
            idempotentGuard.fail(idempotentKey);
            throw e;
        }
    }

    /** 费用报销凭证：借 管理费用，贷 其他应付款-员工。 */
    @Transactional
    public String postExpenseReimbursement(ExpenseReimbursedEvent event) {
        String idempotentKey = "voucher:expense:" + event.getRequestNo();
        if (!idempotentGuard.tryBegin(idempotentKey)) {
            return findExistingVoucherNo("EXPENSE_REIMBURSE", event.getRequestNo());
        }
        try {
            Voucher voucher = voucherFactory.create("EXPENSE_REIMBURSE", event.getRequestNo(),
                    LocalDate.now(), periodOf(LocalDate.now()), List.of(
                            entry("6602", "管理费用", event.getAmount(), null, null, null,
                                    "费用报销 " + event.getCategoryCode()),
                            entry("2241", "其他应付款-员工", null, event.getAmount(),
                                    "EMPLOYEE", event.getApplicant(), "应付员工 " + event.getApplicant())));
            return saveAndApply(idempotentKey, voucher);
        } catch (RuntimeException e) {
            idempotentGuard.fail(idempotentKey);
            throw e;
        }
    }

    /** 公共编排：保存凭证 → 登记总账(延迟双删包住) → 写本地消息表 → 发布领域事件。 */
    private String saveAndApply(String idempotentKey, Voucher voucher) {
        // 期间守卫：期间关闭禁止入账
        Period period = periodRepository.find(voucher.getPeriod())
                .orElseThrow(() -> new ResourceNotFoundException("会计期间不存在: " + voucher.getPeriod()));
        period.assertOpen();
        // 凭证落库（业务单据号唯一约束兜底幂等，见 PO）
        voucherRepository.save(voucher);
        // 总账登记：涉及科目余额缓存执行"延迟双删"
        List<String> balanceKeys = voucher.getEntries().stream()
                .map(e -> "ledger:balance:" + voucher.getPeriod() + ":" + e.getAccountCode())
                .distinct()
                .toList();
        doubleDeleteExecutor.executeAll(balanceKeys, () -> ledgerService.apply(voucher));
        idempotentGuard.complete(idempotentKey);
        // 集成事件（跨系统）走本地消息表：最终一致 + 消费方幂等 + 对账兜底
        Map<String, Object> integrationEvent = new LinkedHashMap<>();
        integrationEvent.put("voucherNo", voucher.getId());
        integrationEvent.put("bizType", voucher.getBizType());
        integrationEvent.put("bizDocNo", voucher.getBizDocNo());
        integrationEvent.put("period", voucher.getPeriod());
        integrationEvent.put("totalDebit", voucher.totalDebit().toString());
        outboxService.append("erp.finance.voucher.posted", integrationEvent);
        // 进程内领域事件发布
        domainEventPublisher.publishAll(voucher.pullDomainEvents());
        return voucher.getId();
    }

    private String findExistingVoucherNo(String bizType, String bizDocNo) {
        return voucherRepository.findByBizDocNo(bizDocNo)
                .map(com.example.erp.domain.finance.Voucher::getId)
                .orElseThrow(() -> new DomainException("重复请求但未找到已生成凭证: " + bizDocNo));
    }

    private VoucherFactory.VoucherEntryData entry(String accountCode, String accountName,
                                                  com.example.erp.domain.shared.model.Money debit,
                                                  com.example.erp.domain.shared.model.Money credit,
                                                  String auxType, String auxCode, String summary) {
        Account account = accountRepository.find(accountCode)
                .orElseThrow(() -> new ResourceNotFoundException("会计科目不存在: " + accountCode));
        return new VoucherFactory.VoucherEntryData(account.getCode(), account.getName(),
                debit, credit, auxType, auxCode, summary);
    }

    private String periodOf(LocalDate date) {
        return "%04d-%02d".formatted(date.getYear(), date.getMonthValue());
    }
}
