package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.expense.preview.GeneratedPreReview;
import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.PreReviewFinding;
import com.example.erp.domain.expense.preview.PreReviewFindingData;
import com.example.erp.domain.expense.preview.RiskSeverity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 预审结果 JSON 解析器：把"模型文本"变成"应用层契约"。
 *
 * 职责边界（与领域护栏严格分开）：
 * 1. 本解析器负责【I/O 层】的严格校验：能否解析、code 是否白名单、
 *    severity 是否枚举、置信度是否越界——失败抛 {@link AiOutputInvalidException}（422）；
 * 2. 领域护栏负责【业务层】校验：evidence/message 必填、条数上限、重复合并——失败抛 DomainException（400）。
 *    两层都查一遍不是冗余，而是让"模型输出坏"和"业务规则不满足"在日志与告警上可区分。
 *
 * 模型如果额外返回 overallRisk，这里直接丢弃：整体风险由领域按 findings 计算。
 */
public class ExpensePreReviewPayloadParser {

    private final ObjectMapper objectMapper;

    public ExpensePreReviewPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedPreReview parse(String raw, String model) {
        String json = AiJsonExtractor.extract(raw);
        Payload payload;
        try {
            payload = objectMapper.readValue(json, Payload.class);
        } catch (Exception e) {
            throw new AiOutputInvalidException("预审结果 JSON 解析失败: " + e.getMessage(), e);
        }
        if (payload.findings() == null) {
            throw new AiOutputInvalidException("预审结果缺少 findings 字段");
        }
        if (payload.findings().size() > ExpensePreReview.MAX_FINDINGS) {
            throw new AiOutputInvalidException("预审结果条目过多（" + payload.findings().size()
                    + " > " + ExpensePreReview.MAX_FINDINGS + "）");
        }

        List<PreReviewFindingData> findings = new ArrayList<>();
        for (Payload.FindingPayload finding : payload.findings()) {
            if (finding == null) {
                throw new AiOutputInvalidException("预审结果中存在空条目");
            }
            if (finding.code() == null || finding.code().isBlank()) {
                throw new AiOutputInvalidException("预审条目缺少 code 字段");
            }
            String code = finding.code().trim().toUpperCase(Locale.ROOT);
            if (!PreReviewFinding.ALLOWED_CODES.contains(code)) {
                throw new AiOutputInvalidException("模型返回未知风险编码: " + finding.code()
                        + "，白名单为 " + PreReviewFinding.ALLOWED_CODES);
            }
            if (finding.severity() == null || finding.severity().isBlank()) {
                throw new AiOutputInvalidException("预审条目[" + code + "]缺少 severity 字段");
            }
            String severity;
            try {
                severity = RiskSeverity.valueOf(finding.severity().trim().toUpperCase(Locale.ROOT)).name();
            } catch (IllegalArgumentException e) {
                throw new AiOutputInvalidException("模型返回未知风险等级: " + finding.severity());
            }
            findings.add(new PreReviewFindingData(code, severity, finding.message(), finding.evidence()));
        }

        double confidence = payload.confidence() == null ? 0.8 : payload.confidence();
        if (confidence < 0 || confidence > 1) {
            throw new AiOutputInvalidException("模型返回的置信度越界: " + confidence);
        }
        return new GeneratedPreReview(findings, model, confidence);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(List<FindingPayload> findings, Double confidence) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record FindingPayload(String code, String severity, String message, String evidence) {
        }
    }
}
