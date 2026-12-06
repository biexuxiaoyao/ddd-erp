package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.expense.preview.GeneratedPreReview;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 预审解析：宽容提取、严格校验；模型自评的 overallRisk 一律不采纳。 */
class ExpensePreReviewPayloadParserTest {

    private final ExpensePreReviewPayloadParser parser =
            new ExpensePreReviewPayloadParser(new ObjectMapper());

    @Test
    void 解析带Markdown围栏的JSON并忽略模型自评风险() {
        String raw = """
                ```json
                {"findings":[{"code":"MISSING_INVOICE","severity":"medium","message":"未附发票影像","evidence":"附件列表为空"}],
                 "confidence":0.9,
                 "overallRisk":"LOW"}
                ```
                """;

        GeneratedPreReview generated = parser.parse(raw, "gpt-test");

        assertEquals(1, generated.findings().size());
        assertEquals("MISSING_INVOICE", generated.findings().get(0).code());
        assertEquals("MEDIUM", generated.findings().get(0).severity());
        assertEquals("gpt-test", generated.model());
        assertTrue(generated.confidence() > 0.8);
        // GeneratedPreReview 根本没有 overallRisk 字段：模型自评值在解析层即被丢弃
    }

    @Test
    void 非JSON内容被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("抱歉，我无法完成预审。", "m"));
    }

    @Test
    void 未知风险编码被拒绝() {
        String raw = "{\"findings\":[{\"code\":\"FAKE_RISK\",\"severity\":\"LOW\","
                + "\"message\":\"说明\",\"evidence\":\"证据\"}],\"confidence\":0.9}";

        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 未知严重级别被拒绝() {
        String raw = "{\"findings\":[{\"code\":\"MISSING_INVOICE\",\"severity\":\"CRITICAL\","
                + "\"message\":\"说明\",\"evidence\":\"证据\"}],\"confidence\":0.9}";

        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 置信度越界被拒绝() {
        String raw = "{\"findings\":[],\"confidence\":1.7}";

        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 缺少findings字段被拒绝() {
        assertThrows(AiOutputInvalidException.class, () -> parser.parse("{\"confidence\":0.9}", "m"));
    }

    @Test
    void 条目超过五条被拒绝() {
        String raw = "{\"findings\":["
                + finding("MISSING_INVOICE") + ","
                + finding("OVER_BUDGET") + ","
                + finding("POLICY_VIOLATION") + ","
                + finding("DUPLICATE_CLAIM") + ","
                + finding("UNUSUAL_TIME") + ","
                + finding("MISSING_INVOICE")
                + "],\"confidence\":0.9}";

        assertThrows(AiOutputInvalidException.class, () -> parser.parse(raw, "m"));
    }

    @Test
    void 缺少置信度时使用保守默认值() {
        String raw = "{\"findings\":[" + finding("MISSING_INVOICE") + "]}";

        GeneratedPreReview generated = parser.parse(raw, "m");

        assertEquals(0.8, generated.confidence());
    }

    private String finding(String code) {
        return "{\"code\":\"" + code + "\",\"severity\":\"LOW\",\"message\":\"说明\",\"evidence\":\"证据\"}";
    }
}
