package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.finance.memo.GeneratedVoucherMemo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 摘要解析：宽容提取 Markdown 围栏，严格校验字段与置信度。 */
class VoucherMemoPayloadParserTest {

    private final VoucherMemoPayloadParser parser = new VoucherMemoPayloadParser(new ObjectMapper());

    @Test
    void 解析带Markdown围栏的JSON() {
        String raw = """
                ```json
                {"text":"采购入库成本结转","confidence":0.91}
                ```
                """;

        GeneratedVoucherMemo memo = parser.parse(raw);

        assertEquals("采购入库成本结转", memo.text());
        assertEquals(0.91, memo.confidence());
    }

    @Test
    void 非法JSON被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("好的，摘要如下：采购入库"));
    }

    @Test
    void 缺少文本被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("{\"confidence\":0.9}"));
    }

    @Test
    void 置信度越界被拒绝() {
        assertThrows(AiOutputInvalidException.class,
                () -> parser.parse("{\"text\":\"采购入库成本结转\",\"confidence\":-0.1}"));
    }
}
