package com.example.erp.application.expense.dto;

import com.example.erp.domain.expense.ExpenseRequest;

import java.time.Instant;
import java.util.List;

/** 费用申请查询结果。 */
public record ExpenseRequestDTO(String requestNo, String orgId, String applicant, String categoryCode,
                                String amount, String reason, String status, String statusDesc,
                                Instant reimbursedAt, List<ApprovalDTO> approvals) {

    public record ApprovalDTO(String approver, String action, String opinion, Instant approvedAt) {
    }

    public static ExpenseRequestDTO from(ExpenseRequest request) {
        List<ApprovalDTO> approvals = request.getApprovalRecords().stream()
                .map(r -> new ApprovalDTO(r.getApprover(), r.getAction(), r.getOpinion(), r.getApprovedAt()))
                .toList();
        return new ExpenseRequestDTO(request.getId(), request.getOrgId(), request.getApplicant(),
                request.getCategoryCode(), request.getAmount().toString(), request.getReason(),
                request.getStatus().name(), request.getStatus().getDescription(),
                request.getReimbursedAt(), approvals);
    }
}
