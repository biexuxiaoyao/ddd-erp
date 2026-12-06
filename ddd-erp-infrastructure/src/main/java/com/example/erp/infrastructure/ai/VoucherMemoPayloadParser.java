package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.finance.memo.GeneratedVoucherMemo;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 凭证摘要 JSON 解析器：宽容提取、严格校验。
 * 长度/数字/日期/借贷等业务规则留给领域护栏，这里只保证"结构上能读懂"。
 */
public class VoucherMemoPayloadParser {

    private final ObjectMapper objectMapper;

    public VoucherMemoPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedVoucherMemo parse(String raw) {
        String json = AiJsonExtractor.extract(raw);
        Payload payload;
        try {
            payload = objectMapper.readValue(json, Payload.class);
        } catch (Exception e) {
            throw new AiOutputInvalidException("凭证摘要 JSON 解析失败: " + e.getMessage(), e);
        }
        if (payload.text() == null || payload.text().isBlank()) {
            throw new AiOutputInvalidException("凭证摘要缺少 text 字段");
        }
        double confidence = payload.confidence() == null ? 0.8 : payload.confidence();
        if (confidence < 0 || confidence > 1) {
            throw new AiOutputInvalidException("模型返回的置信度越界: " + confidence);
        }
        return new GeneratedVoucherMemo(payload.text().trim(), confidence);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(String text, Double confidence) {
    }
}
