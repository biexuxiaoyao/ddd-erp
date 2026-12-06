package com.example.erp.application.expense.preview;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.ai.AiUnavailableException;
import com.example.erp.application.expense.preview.dto.ExpensePreReviewDTO;
import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.expense.ExpenseRequestFactory;
import com.example.erp.domain.expense.ExpenseRequestRepository;
import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.ExpensePreReviewPolicy;
import com.example.erp.domain.expense.preview.ExpensePreReviewRepository;
import com.example.erp.domain.expense.preview.PreReviewFindingData;
import com.example.erp.domain.expense.preview.PreReviewId;
import com.example.erp.domain.expense.preview.PreReviewStatus;
import com.example.erp.domain.expense.preview.RiskSeverity;
import com.example.erp.domain.expense.preview.event.PreReviewAcceptedEvent;
import com.example.erp.domain.expense.preview.event.PreReviewGeneratedEvent;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEvent;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import com.example.erp.domain.shared.model.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 预审用例编排：AI → 置信度门槛 → 领域护栏 → 聚合 → 落库 → 事件；失败不留脏数据。 */
class ExpensePreReviewApplicationServiceTest {

    private FakeExpenseRequestRepository expenses;
    private FakePreReviewRepository preReviews;
    private RecordingPublisher publisher;
    private StubReviewer reviewer;
    private ExpensePreReviewApplicationService service;
    private String expenseId;

    @BeforeEach
    void setUp() {
        ExpenseRequest expense = new ExpenseRequestFactory().create("ORG-1", "alice", "TRAVEL",
                Money.ofYuan("320.00"), "出差高铁票与打车费");
        expenses = new FakeExpenseRequestRepository(expense);
        preReviews = new FakePreReviewRepository();
        publisher = new RecordingPublisher();
        reviewer = new StubReviewer();
        service = new ExpensePreReviewApplicationService(expenses, preReviews, reviewer,
                new ExpensePreReviewPolicy(), publisher);
        expenseId = expense.getId();
    }

    @Test
    void 生成预审时携带报销单上下文并发布事件() {
        String preReviewId = service.generate(expenseId);

        ExpensePreReview saved = preReviews.find(PreReviewId.of(preReviewId)).orElseThrow();
        assertEquals(expenseId, reviewer.lastRequest.expenseId());
        assertEquals("TRAVEL", reviewer.lastRequest.categoryCode());
        assertEquals("¥320.00", reviewer.lastRequest.amount());
        assertEquals(PreReviewStatus.GENERATED, saved.getStatus());
        // 整体风险取 findings 最高等级（MEDIUM + LOW → MEDIUM），与模型无关
        assertEquals(RiskSeverity.MEDIUM, saved.getOverallRisk());
        assertEquals(1, publisher.events.size());
        assertInstanceOf(PreReviewGeneratedEvent.class, publisher.events.get(0));
    }

    @Test
    void 输出不合规时整份拒绝且不落库() {
        reviewer.result = new GeneratedPreReview(List.of(
                new PreReviewFindingData("FAKE_CODE", "LOW", "编造的风险", "无")), "mock", 0.9);

        assertThrows(DomainException.class, () -> service.generate(expenseId));
        assertTrue(preReviews.store.isEmpty());
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void 置信度过低直接拒绝且不落库() {
        reviewer.result = new GeneratedPreReview(List.of(
                new PreReviewFindingData("MISSING_INVOICE", "MEDIUM", "未附发票", "附件为空")), "mock", 0.4);

        assertThrows(AiOutputInvalidException.class, () -> service.generate(expenseId));
        assertTrue(preReviews.store.isEmpty());
    }

    @Test
    void AI服务不可用向上抛出且不落库() {
        reviewer.failure = new AiUnavailableException("模型超时");

        assertThrows(AiUnavailableException.class, () -> service.generate(expenseId));
        assertTrue(preReviews.store.isEmpty());
    }

    @Test
    void 采纳预审发布采纳事件且不影响报销单状态() {
        String preReviewId = service.generate(expenseId);
        publisher.events.clear();

        service.accept(preReviewId, "alice", "风险属实，已要求补充发票");

        ExpensePreReview saved = preReviews.find(PreReviewId.of(preReviewId)).orElseThrow();
        assertEquals(PreReviewStatus.ACCEPTED, saved.getStatus());
        assertEquals("alice", saved.getReviewer());
        assertInstanceOf(PreReviewAcceptedEvent.class, publisher.events.get(0));
        // 报销单状态保持原样（DRAFT），AI 预审没有审批权限
        assertEquals("DRAFT", expenses.find(expenseId).orElseThrow().getStatus().name());
    }

    @Test
    void 忽略预审记录原因且不可重复处理() {
        String preReviewId = service.generate(expenseId);

        service.dismiss(preReviewId, "alice", "预审结论与事实不符");

        ExpensePreReview saved = preReviews.find(PreReviewId.of(preReviewId)).orElseThrow();
        assertEquals(PreReviewStatus.DISMISSED, saved.getStatus());
        assertEquals("预审结论与事实不符", saved.getComment());
        assertThrows(DomainException.class, () -> service.accept(preReviewId, "bob", "补采纳"));
    }

    @Test
    void 查询返回工作台DTO() {
        String preReviewId = service.generate(expenseId);

        ExpensePreReviewDTO dto = service.get(preReviewId);

        assertEquals(preReviewId, dto.preReviewId());
        assertEquals("MEDIUM", dto.overallRisk());
        assertEquals(2, dto.findings().size());
    }

    @Test
    void 报销单不存在时报错() {
        assertThrows(ResourceNotFoundException.class, () -> service.generate("EXP-404"));
    }

    // ---------- 测试替身 ----------

    static class StubReviewer implements ExpensePreReviewer {
        GeneratedPreReview result = new GeneratedPreReview(List.of(
                new PreReviewFindingData("MISSING_INVOICE", "MEDIUM", "未附发票影像", "附件列表为空"),
                new PreReviewFindingData("UNUSUAL_TIME", "LOW", "非工作时段提交", "提交时间落在非工作时段")),
                "mock", 0.88);
        RuntimeException failure;
        PreReviewRequest lastRequest;

        @Override
        public GeneratedPreReview review(PreReviewRequest request) {
            this.lastRequest = request;
            if (failure != null) {
                throw failure;
            }
            return result;
        }
    }

    static class FakeExpenseRequestRepository implements ExpenseRequestRepository {
        private final Map<String, ExpenseRequest> store = new HashMap<>();

        FakeExpenseRequestRepository(ExpenseRequest request) {
            store.put(request.getId(), request);
        }

        @Override
        public void save(ExpenseRequest request) {
            store.put(request.getId(), request);
        }

        @Override
        public Optional<ExpenseRequest> find(String requestNo) {
            return Optional.ofNullable(store.get(requestNo));
        }

        @Override
        public List<ExpenseRequest> findByOrg(String orgId) {
            return store.values().stream().filter(r -> r.getOrgId().equals(orgId)).toList();
        }
    }

    static class FakePreReviewRepository implements ExpensePreReviewRepository {
        private final Map<String, ExpensePreReview> store = new HashMap<>();

        @Override
        public void save(ExpensePreReview preReview) {
            store.put(preReview.getId().value(), preReview);
        }

        @Override
        public Optional<ExpensePreReview> find(PreReviewId id) {
            return Optional.ofNullable(store.get(id.value()));
        }
    }

    static class RecordingPublisher implements DomainEventPublisher {
        private final List<DomainEvent> events = new ArrayList<>();

        @Override
        public void publish(DomainEvent event) {
            events.add(event);
        }
    }
}
