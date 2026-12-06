package com.example.erp.application.expense;

import com.example.erp.application.expense.dto.ExpenseRequestDTO;
import com.example.erp.domain.expense.BankTransferPort;
import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.expense.ExpenseRequestFactory;
import com.example.erp.domain.expense.ExpenseRequestRepository;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import com.example.erp.domain.shared.model.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * 费用申请应用服务。
 *
 * 亮点场景（打款熔断降级）：
 * 报销过账前需要经银行接口打款——MockBankGateway 适配器内部带【熔断器 + 限流器】，
 * 银行接口连续失败会打开熔断，此时报销直接失败（快速失败），不会堆积请求。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseApplicationService {

    private final ExpenseRequestRepository expenseRequestRepository;
    private final ExpenseRequestFactory expenseRequestFactory;
    private final BankTransferPort bankTransferPort;
    private final DomainEventPublisher domainEventPublisher;

    @Transactional
    public String create(CreateExpenseCommand command) {
        ExpenseRequest request = expenseRequestFactory.create(command.orgId(), command.applicant(),
                command.categoryCode(), Money.ofYuan(command.amount()), command.reason());
        expenseRequestRepository.save(request);
        return request.getId();
    }

    @Transactional
    public void submit(String requestNo) {
        ExpenseRequest request = load(requestNo);
        request.submit();
        expenseRequestRepository.save(request);
    }

    /** 批准 → ExpenseApprovedEvent → 预算上下文占用（超预算则本次审批回滚——同事务强一致）。 */
    @Transactional
    public void approve(String requestNo, ExpenseDecisionCommand command) {
        ExpenseRequest request = load(requestNo);
        request.approve(command.approver(), command.opinion(), Instant.now());
        expenseRequestRepository.save(request);
        domainEventPublisher.publishAll(request.pullDomainEvents());
    }

    @Transactional
    public void reject(String requestNo, ExpenseDecisionCommand command) {
        ExpenseRequest request = load(requestNo);
        request.reject(command.approver(), command.opinion(), Instant.now());
        expenseRequestRepository.save(request);
    }

    /** 报销：银行打款(熔断/限流保护) → 状态流转 → 事件(预算消耗+凭证生成)。 */
    @Transactional
    public void reimburse(String requestNo) {
        ExpenseRequest request = load(requestNo);
        BankTransferPort.BankTransferResult result = bankTransferPort.transfer(
                new BankTransferPort.BankTransferRequest(request.getId(), request.getApplicant(),
                        request.getAmount(), "费用报销 " + request.getReason()));
        if (!result.success()) {
            throw new DomainException("银行打款失败: " + result.message());
        }
        log.info("报销打款成功 requestNo={} bankTxnNo={}", requestNo, result.bankTxnNo());
        request.reimburse(Instant.now());
        expenseRequestRepository.save(request);
        domainEventPublisher.publishAll(request.pullDomainEvents());
    }

    private ExpenseRequest load(String requestNo) {
        return expenseRequestRepository.find(requestNo)
                .orElseThrow(() -> new ResourceNotFoundException("费用申请不存在: " + requestNo));
    }
}
