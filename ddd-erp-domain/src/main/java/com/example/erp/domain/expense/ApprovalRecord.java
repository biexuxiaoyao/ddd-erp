package com.example.erp.domain.expense;

import com.example.erp.domain.shared.Entity;

import java.time.Instant;

/**
 * 审批记录（聚合内实体）。
 * 建模决策：审批流【不引入工作流引擎】——费用报销是单级/少级固定审批，
 * 状态机 + 审批记录表已满足需求；多级会签/加签/跳转才值得引入流程引擎（见建模决策表）。
 */
public class ApprovalRecord extends Entity<Long> {

    private final Long id;
    private final String approver;
    private final String action;
    private final String opinion;
    private final Instant approvedAt;

    ApprovalRecord(Long id, String approver, String action, String opinion, Instant approvedAt) {
        this.id = id;
        this.approver = approver;
        this.action = action;
        this.opinion = opinion;
        this.approvedAt = approvedAt;
    }

    public static ApprovalRecord of(String approver, String action, String opinion, Instant at) {
        return new ApprovalRecord(null, approver, action, opinion, at);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static ApprovalRecord reconstitute(Long id, String approver, String action, String opinion, Instant approvedAt) {
        return new ApprovalRecord(id, approver, action, opinion, approvedAt);
    }

    @Override
    public Long getId() {
        return id;
    }

    public String getApprover() { return approver; }
    public String getAction() { return action; }
    public String getOpinion() { return opinion; }
    public Instant getApprovedAt() { return approvedAt; }
}
