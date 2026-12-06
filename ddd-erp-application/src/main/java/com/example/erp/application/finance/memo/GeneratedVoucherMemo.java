package com.example.erp.application.finance.memo;

/**
 * AI 生成的原始摘要建议（应用层契约）。
 * 还不是领域对象：先经 {@code VoucherMemoPolicy} 校验，才转成 {@code VoucherMemoSuggestion}。
 */
public record GeneratedVoucherMemo(String text, double confidence) {
}
