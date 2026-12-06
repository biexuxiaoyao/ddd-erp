package com.example.erp.domain.finance.memo;

import com.example.erp.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 凭证摘要护栏：长度、数字/金额、日期、借/贷字样、低置信度人工复核。 */
class VoucherMemoPolicyTest {

    private final VoucherMemoPolicy policy = new VoucherMemoPolicy();

    private VoucherMemoSuggestion suggestion(String text, double confidence) {
        return new VoucherMemoSuggestion(text, confidence, List.of());
    }

    @Test
    void 合规摘要通过() {
        assertDoesNotThrow(() -> policy.review(suggestion("采购入库成本结转", 0.9)));
    }

    @Test
    void 包含金额或数字被拒绝() {
        assertThrows(DomainException.class, () -> policy.review(suggestion("支付货款一百元并结转成本", 0.9)));
        assertThrows(DomainException.class, () -> policy.review(suggestion("支付货款¥100并结转成本", 0.9)));
        assertThrows(DomainException.class, () -> policy.review(suggestion("报销交通费120元整", 0.9)));
    }

    @Test
    void 包含日期被拒绝() {
        assertThrows(DomainException.class, () -> policy.review(suggestion("十二月采购入库成本结转", 0.9)));
        assertThrows(DomainException.class, () -> policy.review(suggestion("十二月采购入库结转", 0.9)));
    }

    @Test
    void 长度不足或过长被拒绝() {
        assertThrows(DomainException.class, () -> policy.review(suggestion("结转成本", 0.9)));
        assertThrows(DomainException.class,
                () -> policy.review(suggestion("业务".repeat(26), 0.9)));
        assertTrue(policy.violations("结转成本").stream().anyMatch(v -> v.contains("长度")));
    }

    @Test
    void 包含借贷字样被拒绝() {
        assertThrows(DomainException.class, () -> policy.review(suggestion("借采购入库成本结转", 0.9)));
        assertThrows(DomainException.class, () -> policy.review(suggestion("贷应付账款核销处理", 0.9)));
    }

    @Test
    void 低置信度追加人工复核提示() {
        VoucherMemoSuggestion reviewed = policy.review(suggestion("采购入库成本结转", 0.5));

        assertTrue(reviewed.warnings().contains("建议人工复核"));
        assertEquals(0.5, reviewed.confidence());
    }
}
