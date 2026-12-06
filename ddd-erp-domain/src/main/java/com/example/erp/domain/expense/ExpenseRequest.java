package com.example.erp.domain.expense;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.domain.expense.event.ExpenseApprovedEvent;
import com.example.erp.domain.expense.event.ExpenseReimbursedEvent;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 费用申请聚合根。
 *
 * DDD 要点：
 * 1. 状态机：DRAFT → SUBMITTED → APPROVED/REJECTED → REIMBURSED；
 * 2. 批准后发布 ExpenseApprovedEvent → 预算上下文"占用"（事件驱动，同事务强一致）；
 * 3. 报销发布 ExpenseReimbursedEvent（携带科目信息）→ 财务上下文生成凭证 + 预算"消耗"。
 */
@Getter
public class ExpenseRequest extends AggregateRoot<String> {

    private final String requestNo;
    private final String orgId;
    private final String applicant;
    private final String categoryCode;
    private final Money amount;
    private final String reason;
    private ExpenseStatus status;
    private final List<ApprovalRecord> approvalRecords = new ArrayList<>();
    private Instant reimbursedAt;

    ExpenseRequest(String requestNo, String orgId, String applicant, String categoryCode,
                   Money amount, String reason) {
        Objects.requireNonNull(requestNo, "申请单号不能为空");
        Objects.requireNonNull(orgId, "组织不能为空");
        Objects.requireNonNull(categoryCode, "费用类别不能为空");
        Objects.requireNonNull(amount, "金额不能为空");
        this.requestNo = requestNo;
        this.orgId = orgId;
        this.applicant = applicant;
        this.categoryCode = categoryCode;
        this.amount = amount;
        this.reason = reason;
        this.status = ExpenseStatus.DRAFT;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static ExpenseRequest reconstitute(String requestNo, String orgId, String applicant,
                                              String categoryCode, Money amount, String reason,
                                              ExpenseStatus status, Instant reimbursedAt) {
        ExpenseRequest request = new ExpenseRequest(requestNo, orgId, applicant, categoryCode, amount, reason);
        request.status = status;
        request.reimbursedAt = reimbursedAt;
        return request;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public void restoreApproval(ApprovalRecord record) {
        this.approvalRecords.add(record);
    }

    public void submit() {
        if (status != ExpenseStatus.DRAFT) {
            throw new DomainException("只有草稿可以提交");
        }
        this.status = ExpenseStatus.SUBMITTED;
    }

    public void approve(String approver, String opinion, Instant at) {
        if (status != ExpenseStatus.SUBMITTED) {
            throw new DomainException("只有待审批状态可以批准");
        }
        this.status = ExpenseStatus.APPROVED;
        this.approvalRecords.add(ApprovalRecord.of(approver, "APPROVE", opinion, at));
        registerEvent(new ExpenseApprovedEvent(requestNo, orgId, categoryCode, amount, applicant));
    }

    public void reject(String approver, String opinion, Instant at) {
        if (status != ExpenseStatus.SUBMITTED) {
            throw new DomainException("只有待审批状态可以驳回");
        }
        this.status = ExpenseStatus.REJECTED;
        this.approvalRecords.add(ApprovalRecord.of(approver, "REJECT", opinion, at));
    }

    /** 报销过账：预算消耗 + 生成凭证（由应用层编排），聚合只记录状态与事件。 */
    public void reimburse(Instant at) {
        if (status != ExpenseStatus.APPROVED) {
            throw new DomainException("只有已批准的申请可以报销");
        }
        this.status = ExpenseStatus.REIMBURSED;
        this.reimbursedAt = at;
        registerEvent(new ExpenseReimbursedEvent(requestNo, orgId, categoryCode, amount, applicant));
    }

    @Override
    public String getId() {
        return requestNo;
    }
}
