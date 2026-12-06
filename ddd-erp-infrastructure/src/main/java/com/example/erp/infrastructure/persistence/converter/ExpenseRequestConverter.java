package com.example.erp.infrastructure.persistence.converter;

import com.example.erp.domain.expense.ApprovalRecord;
import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.po.ApprovalRecordPO;
import com.example.erp.infrastructure.persistence.po.ExpenseRequestPO;

import java.util.ArrayList;

/** 费用申请聚合 ↔ PO 转换器（审批记录可追加 → 全量同步）。 */
public final class ExpenseRequestConverter {

    private ExpenseRequestConverter() {
    }

    public static ExpenseRequestPO toPO(ExpenseRequest request) {
        ExpenseRequestPO po = new ExpenseRequestPO();
        po.setRequestNo(request.getId());
        copyScalars(request, po);
        po.setApprovals(new ArrayList<>(request.getApprovalRecords().stream()
                .map(r -> toRecordPO(r, po)).toList()));
        return po;
    }

    public static void copy(ExpenseRequest source, ExpenseRequestPO target) {
        copyScalars(source, target);
        target.getApprovals().clear();
        target.getApprovals().addAll(source.getApprovalRecords().stream()
                .map(r -> toRecordPO(r, target)).toList());
    }

    public static ExpenseRequest toAggregate(ExpenseRequestPO po) {
        ExpenseRequest request = ExpenseRequest.reconstitute(po.getRequestNo(), po.getOrgId(), po.getApplicant(),
                po.getCategoryCode(), Money.of(po.getAmount()), po.getReason(), po.getStatus(), po.getReimbursedAt());
        for (ApprovalRecordPO r : po.getApprovals()) {
            request.restoreApproval(ApprovalRecord.reconstitute(r.getId(), r.getApprover(),
                    r.getAction(), r.getOpinion(), r.getApprovedAt()));
        }
        return request;
    }

    private static void copyScalars(ExpenseRequest request, ExpenseRequestPO po) {
        po.setOrgId(request.getOrgId());
        po.setApplicant(request.getApplicant());
        po.setCategoryCode(request.getCategoryCode());
        po.setAmount(request.getAmount().amount());
        po.setReason(request.getReason());
        po.setStatus(request.getStatus());
        po.setReimbursedAt(request.getReimbursedAt());
    }

    private static ApprovalRecordPO toRecordPO(ApprovalRecord record, ExpenseRequestPO po) {
        ApprovalRecordPO recordPO = new ApprovalRecordPO();
        recordPO.setApprover(record.getApprover());
        recordPO.setAction(record.getAction());
        recordPO.setOpinion(record.getOpinion());
        recordPO.setApprovedAt(record.getApprovedAt());
        recordPO.setRequest(po);
        return recordPO;
    }
}
