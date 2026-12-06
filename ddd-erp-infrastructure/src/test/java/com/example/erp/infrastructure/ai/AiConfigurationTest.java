package com.example.erp.infrastructure.ai;

import com.example.erp.application.expense.preview.ExpensePreReviewer;
import com.example.erp.application.finance.memo.VoucherMemoAdvisor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI 配置：默认值安全，spring-ai 模式缺 Key 必须 fail fast，有 Key 时切换真实适配器。 */
class AiConfigurationTest {

    @Test
    void 未配置时默认走Mock且无Key() {
        AiProperties properties = new AiProperties(null, null, null, null, null);

        assertEquals("mock", properties.providerOrDefault());
        assertEquals("gpt-4o-mini", properties.modelOrDefault());
        assertEquals("https://api.openai.com", properties.baseUrlOrDefault());
        assertFalse(properties.hasApiKey());
    }

    @Test
    void provider为springAi但Key为空时启动即失败() {
        AiConfiguration configuration = new AiConfiguration();
        AiProperties properties = new AiProperties("spring-ai", "gpt-4o-mini", "  ", null, 0.6);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> configuration.aiChatClient(properties));
        assertTrue(failure.getMessage().contains("app.ai.api-key"));
    }

    @Test
    void 无ChatClient时端口装配为Mock() {
        AiConfiguration configuration = new AiConfiguration();
        AiProperties properties = new AiProperties("mock", "mock-deterministic", null, null, 0.6);
        ObjectMapper objectMapper = new ObjectMapper();

        ExpensePreReviewer reviewer = configuration.expensePreReviewer(
                providerOf(null), properties, new ExpensePreReviewPayloadParser(objectMapper));
        VoucherMemoAdvisor advisor = configuration.voucherMemoAdvisor(
                providerOf(null), new VoucherMemoPayloadParser(objectMapper));

        assertInstanceOf(MockExpensePreReviewer.class, reviewer);
        assertInstanceOf(MockVoucherMemoAdvisor.class, advisor);
    }

    @Test
    void 有ChatClient时端口装配为真实适配器() {
        AiConfiguration configuration = new AiConfiguration();
        AiProperties properties = new AiProperties("spring-ai", "gpt-4o-mini",
                "test-key", "http://127.0.0.1:1", 0.6);
        ObjectMapper objectMapper = new ObjectMapper();
        ChatClient chatClient = configuration.aiChatClient(properties);

        ExpensePreReviewer reviewer = configuration.expensePreReviewer(
                providerOf(chatClient), properties, new ExpensePreReviewPayloadParser(objectMapper));
        VoucherMemoAdvisor advisor = configuration.voucherMemoAdvisor(
                providerOf(chatClient), new VoucherMemoPayloadParser(objectMapper));

        assertInstanceOf(SpringAiExpensePreReviewer.class, reviewer);
        assertInstanceOf(SpringAiVoucherMemoAdvisor.class, advisor);
    }

    /** 极简 ObjectProvider 替身：只关心"容器里有没有 ChatClient"。 */
    private static ObjectProvider<ChatClient> providerOf(ChatClient chatClient) {
        return new ObjectProvider<>() {
            @Override
            public ChatClient getObject(Object... args) {
                return chatClient;
            }

            @Override
            public ChatClient getObject() {
                return chatClient;
            }

            @Override
            public ChatClient getIfAvailable() {
                return chatClient;
            }

            @Override
            public ChatClient getIfUnique() {
                return chatClient;
            }

            @Override
            public Iterator<ChatClient> iterator() {
                return chatClient == null ? List.<ChatClient>of().iterator() : List.of(chatClient).iterator();
            }
        };
    }
}
