package com.example.erp.application.finance.memo;

import com.example.erp.domain.finance.memo.VoucherMemoPolicy;
import com.example.erp.domain.finance.memo.VoucherMemoSuggestion;
import com.example.erp.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 摘要辅助用例：调端口 → 领域护栏 → 返回建议；只读、不写库。 */
class VoucherMemoAssistServiceTest {

    private final StubAdvisor advisor = new StubAdvisor();
    private final VoucherMemoAssistService service = new VoucherMemoAssistService(advisor, new VoucherMemoPolicy());

    @Test
    void 正常返回建议并传递业务上下文() {
        VoucherMemoSuggestion suggestion = service.suggest("采购", List.of("1405 库存商品"), "采购入库");

        assertEquals("采购入库成本结转", suggestion.text());
        assertEquals("采购", advisor.lastRequest.businessType());
        assertEquals(List.of("1405 库存商品"), advisor.lastRequest.accountNames());
        assertEquals("采购入库", advisor.lastRequest.summaryHint());
        assertTrue(suggestion.warnings().isEmpty());
    }

    @Test
    void 低置信度追加人工复核提示() {
        advisor.result = new GeneratedVoucherMemo("采购入库成本结转", 0.5);

        VoucherMemoSuggestion suggestion = service.suggest("采购", List.of(), null);

        assertTrue(suggestion.warnings().contains("建议人工复核"));
    }

    @Test
    void 不合规摘要被领域护栏拒绝() {
        advisor.result = new GeneratedVoucherMemo("支付货款120元", 0.9);

        assertThrows(DomainException.class, () -> service.suggest("付款", List.of(), null));
    }

    @Test
    void 业务类型为空直接拒绝且不调用模型() {
        assertThrows(DomainException.class, () -> service.suggest(" ", List.of(), null));
        assertNull(advisor.lastRequest);
    }

    // ---------- 测试替身 ----------

    static class StubAdvisor implements VoucherMemoAdvisor {
        GeneratedVoucherMemo result = new GeneratedVoucherMemo("采购入库成本结转", 0.9);
        VoucherMemoRequest lastRequest;

        @Override
        public GeneratedVoucherMemo advise(VoucherMemoRequest request) {
            this.lastRequest = request;
            return result;
        }
    }
}
