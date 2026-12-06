package com.example.erp.infrastructure.ai;

import com.example.erp.application.expense.preview.ExpensePreReviewer;
import com.example.erp.application.finance.memo.VoucherMemoAdvisor;
import com.example.erp.domain.expense.preview.ExpensePreReviewPolicy;
import com.example.erp.domain.expense.preview.ExpensePreReviewRepository;
import com.example.erp.domain.finance.memo.VoucherMemoPolicy;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.api.ResponseFormat;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 适配器装配。
 *
 * 设计取舍（与电商参考实现一致）：
 * 1. 【不依赖 Starter 的自动装配】——按需手动构建 ChatClient。
 *    Spring AI 1.1.x 的 OpenAI Starter 在未配置 Key 时会尝试装配语音/图像/向量等
 *    无关模型并直接启动失败；把 `spring.ai.model.*` 设为 none（见 application.yml）
 *    并手动构建 ChatClient，才能做到"默认 Mock、无需 Key、开箱可运行"；
 * 2. 只有 app.ai.provider=spring-ai 时才创建真实 ChatClient Bean，
 *    其余情况端口 Bean 返回确定性 Mock —— 二选一由容器中的 ChatClient 是否存在决定；
 * 3. provider=spring-ai 但 Key 为空时【fail fast】，避免"看起来能跑、一调就 401"。
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {

    /**
     * 真实模型客户端：仅 spring-ai 模式创建。
     * 用 OpenAI 兼容协议构建，换 DeepSeek/通义只需改 app.ai.base-url + app.ai.model。
     */
    @Bean
    @ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "spring-ai")
    public ChatClient aiChatClient(AiProperties properties) {
        if (!properties.hasApiKey()) {
            throw new IllegalStateException(
                    "app.ai.provider=spring-ai，但 app.ai.api-key 为空；"
                            + "请设置环境变量 SPRING_AI_OPENAI_API_KEY（或改用 app.ai.provider=mock）");
        }
        OpenAiApi openAiApi = OpenAiApi.builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrlOrDefault())
                .build();
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(properties.modelOrDefault())
                        // 强制 JSON 输出：兼容 OpenAI 的网关/Ollama 均支持 json_object
                        .responseFormat(ResponseFormat.builder()
                                .type(ResponseFormat.Type.JSON_OBJECT)
                                .build())
                        .build())
                .build();
        return ChatClient.builder(chatModel).build();
    }

    @Bean
    public ExpensePreReviewPayloadParser expensePreReviewPayloadParser(ObjectMapper objectMapper) {
        return new ExpensePreReviewPayloadParser(objectMapper);
    }

    @Bean
    public VoucherMemoPayloadParser voucherMemoPayloadParser(ObjectMapper objectMapper) {
        return new VoucherMemoPayloadParser(objectMapper);
    }

    /** 费用预审端口：有真实 ChatClient 用 Spring AI 适配器，否则用确定性 Mock。 */
    @Bean
    public ExpensePreReviewer expensePreReviewer(ObjectProvider<ChatClient> chatClients,
                                                 AiProperties properties,
                                                 ExpensePreReviewPayloadParser parser) {
        ChatClient chatClient = chatClients.getIfAvailable();
        if (chatClient == null) {
            return new MockExpensePreReviewer();
        }
        return new SpringAiExpensePreReviewer(chatClient, parser, properties.modelOrDefault());
    }

    /** 凭证摘要端口：有真实 ChatClient 用 Spring AI 适配器，否则用确定性 Mock。 */
    @Bean
    public VoucherMemoAdvisor voucherMemoAdvisor(ObjectProvider<ChatClient> chatClients,
                                                 VoucherMemoPayloadParser parser) {
        ChatClient chatClient = chatClients.getIfAvailable();
        if (chatClient == null) {
            return new MockVoucherMemoAdvisor();
        }
        return new SpringAiVoucherMemoAdvisor(chatClient, parser);
    }

    @Bean
    public ExpensePreReviewPolicy expensePreReviewPolicy() {
        return new ExpensePreReviewPolicy();
    }

    @Bean
    public VoucherMemoPolicy voucherMemoPolicy() {
        return new VoucherMemoPolicy();
    }

    @Bean
    public ExpensePreReviewRepository expensePreReviewRepository() {
        return new InMemoryExpensePreReviewRepository();
    }
}
