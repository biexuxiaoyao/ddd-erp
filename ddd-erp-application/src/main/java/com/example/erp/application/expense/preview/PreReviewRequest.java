package com.example.erp.application.expense.preview;

/**
 * 预审请求：只携带"判断风险真正需要的报销单上下文"。
 *
 * 设计要点：
 * 1. 不传申请人银行卡、身份证等 PII——最小必要原则；
 * 2. 不传审批人/审批意见：AI 不参与审批决策，只做风险提示；
 * 3. 这是应用层 DTO，不是领域对象，描述"一次 AI 调用"而非业务规则。
 */
public record PreReviewRequest(String expenseId, String orgId, String categoryCode,
                               String amount, String reason) {
}
