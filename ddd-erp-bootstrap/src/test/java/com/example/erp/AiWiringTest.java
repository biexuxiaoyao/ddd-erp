package com.example.erp;

import com.example.erp.application.expense.preview.ExpensePreReviewer;
import com.example.erp.application.finance.memo.VoucherMemoAdvisor;
import com.example.erp.domain.expense.preview.ExpensePreReviewRepository;
import com.example.erp.infrastructure.ai.InMemoryExpensePreReviewRepository;
import com.example.erp.infrastructure.ai.MockExpensePreReviewer;
import com.example.erp.infrastructure.ai.MockVoucherMemoAdvisor;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 启动装配冒烟测试：默认配置（app.ai.provider=mock）必须无需 API Key 就能启动，
 * 且两个 AI 端口都装配为确定性 Mock。
 *
 * 这个测试专门防住一类回归：Spring AI Starter 在无 Key 时自动装配其他模型导致启动失败。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class AiWiringTest {

    @Autowired
    private ExpensePreReviewer expensePreReviewer;

    @Autowired
    private VoucherMemoAdvisor voucherMemoAdvisor;

    @Autowired
    private ExpensePreReviewRepository expensePreReviewRepository;

    @Autowired
    private ObjectProvider<ChatClient> chatClients;

    @Test
    void 默认Mock模式无需Key即可完成装配() {
        assertInstanceOf(MockExpensePreReviewer.class, expensePreReviewer);
        assertInstanceOf(MockVoucherMemoAdvisor.class, voucherMemoAdvisor);
        assertInstanceOf(InMemoryExpensePreReviewRepository.class, expensePreReviewRepository);
        assertNull(chatClients.getIfAvailable());
    }
}
