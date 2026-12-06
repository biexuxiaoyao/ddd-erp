package com.example.erp.infrastructure.ai;

import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.ExpensePreReviewRepository;
import com.example.erp.domain.expense.preview.PreReviewId;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 内存版预审报告仓储（教学演示用）。
 * 生产替换为 JPA 实现即可，领域层与用例代码不需要改——这就是仓储接口的价值。
 */
public class InMemoryExpensePreReviewRepository implements ExpensePreReviewRepository {

    private final ConcurrentMap<String, ExpensePreReview> store = new ConcurrentHashMap<>();

    @Override
    public void save(ExpensePreReview preReview) {
        store.put(preReview.getId().value(), preReview);
    }

    @Override
    public Optional<ExpensePreReview> find(PreReviewId id) {
        return Optional.ofNullable(store.get(id.value()));
    }
}
