package com.example.erp.domain.expense.preview;

import java.util.Objects;
import java.util.UUID;

/** 预审报告标识（值对象）：避免把裸 String 到处传，防止和 expenseId 混用。 */
public record PreReviewId(String value) {

    public PreReviewId {
        Objects.requireNonNull(value, "预审报告ID不能为空");
    }

    public static PreReviewId generate() {
        return new PreReviewId("PR-" + UUID.randomUUID().toString().substring(0, 8));
    }

    public static PreReviewId of(String value) {
        return new PreReviewId(value);
    }
}
