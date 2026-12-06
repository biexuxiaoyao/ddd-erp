package com.example.erp.application.expense.preview;

/**
 * 费用预审端口（Port）——应用层定义"我需要什么能力"，基础设施层用 Spring AI 实现。
 *
 * 为什么端口在应用层而不是领域层？
 * "调用大模型"本身不是业务规则；真正的不变量（风险定级、状态机、证据要求）在领域层。
 * 把外部 AI 挡在应用层，领域模型可以对 AI 一无所知，也便于用 Mock 做离线测试。
 */
public interface ExpensePreReviewer {

    GeneratedPreReview review(PreReviewRequest request);
}
