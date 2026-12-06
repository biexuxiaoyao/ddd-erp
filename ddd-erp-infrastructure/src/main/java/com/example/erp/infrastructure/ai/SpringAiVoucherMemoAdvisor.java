package com.example.erp.infrastructure.ai;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.ai.AiUnavailableException;
import com.example.erp.application.finance.memo.GeneratedVoucherMemo;
import com.example.erp.application.finance.memo.VoucherMemoAdvisor;
import com.example.erp.application.finance.memo.VoucherMemoRequest;
import org.springframework.ai.chat.client.ChatClient;

/**
 * Spring AI 凭证摘要适配器（读路径：只生成建议文本，不写库、不改凭证）。
 *
 * 提示词里先声明"摘要规则"，领域护栏再查一遍——
 * 提示词是概率性的，领域校验是确定性的，AI 接入必须两者都有。
 */
public class SpringAiVoucherMemoAdvisor implements VoucherMemoAdvisor {

    private static final String SYSTEM_PROMPT = """
            你是企业财务共享中心的记账助手。请根据业务类型与会计科目，给会计推荐一条中文凭证摘要。
            硬性要求：
            1. 只输出一个 JSON 对象，不要 Markdown 代码块，不要任何解释文字；
            2. JSON 结构：{"text": string, "confidence": number}
            3. text 为 8~50 个汉字，概括业务实质；
            4. 不得包含任何数字或金额；
            5. 不得包含日期（年月日都算）；
            6. 不得包含"借""贷"字样；
            7. confidence 是你对这条摘要准确度的估计，范围 0~1。
            """;

    private final ChatClient chatClient;
    private final VoucherMemoPayloadParser parser;

    public SpringAiVoucherMemoAdvisor(ChatClient chatClient, VoucherMemoPayloadParser parser) {
        this.chatClient = chatClient;
        this.parser = parser;
    }

    @Override
    public GeneratedVoucherMemo advise(VoucherMemoRequest request) {
        String userPrompt = """
                业务类型：%s
                会计科目：%s
                业务提示：%s
                """.formatted(
                request.businessType(),
                request.accountNames().isEmpty() ? "未提供" : String.join("、", request.accountNames()),
                request.summaryHint() == null || request.summaryHint().isBlank() ? "未提供" : request.summaryHint());
        try {
            String raw = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .call()
                    .content();
            return parser.parse(raw);
        } catch (AiOutputInvalidException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiUnavailableException("调用凭证摘要模型失败: " + e.getMessage(), e);
        }
    }
}
