package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.ai.AiUnavailableException;
import com.example.erp.application.expense.preview.ExpensePreReviewer;
import com.example.erp.application.expense.preview.GeneratedPreReview;
import com.example.erp.application.expense.preview.PreReviewRequest;
import org.springframework.ai.chat.client.ChatClient;

/**
 * Spring AI 费用预审适配器（ACL：把外部模型的"自由文本"翻译成内部契约）。
 *
 * 关键取舍：
 * 1. 只依赖 ChatClient 抽象，不绑定 OpenAI——换 DeepSeek/通义只需改配置；
 * 2. 提示词负责"尽量说对"，解析器 + 领域护栏负责"保证不会错"；
 * 3. 提示词明确禁止编造发票号、禁止给出审批结论——但真正的兜底在领域模型
 *    （ExpensePreReview 根本没有"批准报销"的方法）；
 * 4. 超时/限流/鉴权失败统一抛 {@link AiUnavailableException}，让上层决定降级。
 */
public class SpringAiExpensePreReviewer implements ExpensePreReviewer {

    private static final String SYSTEM_PROMPT = """
            你是财务共享中心的费用报销预审助手。请阅读报销单信息，输出风险预审 JSON：
            {"findings": [{"code": "MISSING_INVOICE|OVER_BUDGET|POLICY_VIOLATION|DUPLICATE_CLAIM|UNUSUAL_TIME",
                           "severity": "LOW|MEDIUM|HIGH",
                           "message": string,
                           "evidence": string}],
             "confidence": 0-1}
            硬性要求：
            1. 只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字；
            2. findings 最多 5 条；没有发现风险时返回空数组 [];
            3. 每条 finding 必须给出 evidence，且证据只能来自报销单中已提供的信息，
               不得编造发票号、金额、日期或审批记录；
            4. 不得输出"批准/驳回/同意报销"等审批结论，你只做风险提示；
            5. 不确定时降低 confidence，不要为了凑满条目而虚构风险。
            """;

    private final ChatClient chatClient;
    private final ExpensePreReviewPayloadParser parser;
    private final String model;

    public SpringAiExpensePreReviewer(ChatClient chatClient, ExpensePreReviewPayloadParser parser, String model) {
        this.chatClient = chatClient;
        this.parser = parser;
        this.model = model;
    }

    @Override
    public GeneratedPreReview review(PreReviewRequest request) {
        String userPrompt = """
                报销单号：%s
                组织：%s
                费用类别：%s
                报销金额：%s
                报销事由：%s
                """.formatted(
                request.expenseId(),
                request.orgId() == null ? "未提供" : request.orgId(),
                request.categoryCode() == null ? "未提供" : request.categoryCode(),
                request.amount() == null ? "未提供" : request.amount(),
                request.reason() == null ? "未提供" : request.reason());
        try {
            String raw = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .call()
                    .content();
            return parser.parse(raw, model);
        } catch (AiOutputInvalidException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiUnavailableException("调用费用预审模型失败: " + e.getMessage(), e);
        }
    }
}
