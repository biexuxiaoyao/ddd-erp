package com.example.erp.domain.expense.preview;

import java.util.Optional;

/**
 * 预审报告仓储：领域层定义能力，基础设施层决定存哪里。
 * 教学实现为内存仓储；生产可替换为 JPA 实现而无需修改用例。
 */
public interface ExpensePreReviewRepository {

    void save(ExpensePreReview preReview);

    Optional<ExpensePreReview> find(PreReviewId id);
}
