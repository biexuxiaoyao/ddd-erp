package com.example.erp.application.expense.preview;

import com.example.erp.application.ai.AiOutputInvalidException;
import com.example.erp.application.expense.preview.dto.ExpensePreReviewDTO;
import com.example.erp.domain.expense.ExpenseRequest;
import com.example.erp.domain.expense.ExpenseRequestRepository;
import com.example.erp.domain.expense.preview.ExpensePreReview;
import com.example.erp.domain.expense.preview.ExpensePreReviewPolicy;
import com.example.erp.domain.expense.preview.ExpensePreReviewRepository;
import com.example.erp.domain.expense.preview.PreReviewFinding;
import com.example.erp.domain.expense.preview.PreReviewId;
import com.example.erp.domain.shared.ResourceNotFoundException;
import com.example.erp.domain.shared.event.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 费用报销 AI 预审用例编排。
 *
 * 顺序不可颠倒：加载报销单 → 调 AI 端口 → 置信度门槛 → 领域护栏清洗
 * → 聚合不变量（风险定级）→ 落库 → 发事件。
 * 任何一步失败都不会产生"半成品预审报告"，更不会改变报销单状态。
 *
 * 关键边界：本服务【只写预审报告】，报销审批仍由 ExpenseApplicationService 人工完成；
 * 即使 AI 判定"无风险"，也不会替财务按下批准键。
 */
@Service
@RequiredArgsConstructor
public class ExpensePreReviewApplicationService {

    private final ExpenseRequestRepository expenseRequestRepository;
    private final ExpensePreReviewRepository expensePreReviewRepository;
    private final ExpensePreReviewer expensePreReviewer;
    private final ExpensePreReviewPolicy expensePreReviewPolicy;
    private final DomainEventPublisher domainEventPublisher;

    /** 用例：为指定报销单生成一份待财务确认的风险预审报告，返回报告ID。 */
    @Transactional
    public String generate(String expenseId) {
        ExpenseRequest expense = expenseRequestRepository.find(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("费用申请不存在: " + expenseId));

        PreReviewRequest request = new PreReviewRequest(expense.getId(), expense.getOrgId(),
                expense.getCategoryCode(), expense.getAmount().toString(), expense.getReason());
        GeneratedPreReview generated = expensePreReviewer.review(request);

        if (generated.confidence() < ExpensePreReview.MIN_CONFIDENCE) {
            throw new AiOutputInvalidException("AI 预审置信度不足（" + generated.confidence()
                    + " < " + ExpensePreReview.MIN_CONFIDENCE + "），请重新生成或改为人工审核");
        }

        // 模型原始输出 → 领域护栏校验/清洗（白名单、证据、条数、严重级别）→ 合法值对象
        List<PreReviewFinding> findings = expensePreReviewPolicy.sanitize(generated.findings());

        ExpensePreReview preReview = ExpensePreReview.generate(expenseId, findings,
                generated.model(), generated.confidence());
        expensePreReviewRepository.save(preReview);
        domainEventPublisher.publishAll(preReview.pullDomainEvents());
        return preReview.getId().value();
    }

    /** 用例：财务采纳预审建议（只改预审报告，不动报销单）。 */
    @Transactional
    public void accept(String preReviewId, String reviewer, String comment) {
        ExpensePreReview preReview = load(preReviewId);
        preReview.accept(reviewer, comment);
        expensePreReviewRepository.save(preReview);
        domainEventPublisher.publishAll(preReview.pullDomainEvents());
    }

    /** 用例：财务忽略预审建议，必须记录原因。 */
    @Transactional
    public void dismiss(String preReviewId, String reviewer, String reason) {
        ExpensePreReview preReview = load(preReviewId);
        preReview.dismiss(reviewer, reason);
        expensePreReviewRepository.save(preReview);
    }

    /** 查询单份预审报告（财务工作台）。 */
    @Transactional(readOnly = true)
    public ExpensePreReviewDTO get(String preReviewId) {
        return ExpensePreReviewDTO.from(load(preReviewId));
    }

    private ExpensePreReview load(String preReviewId) {
        return expensePreReviewRepository.find(PreReviewId.of(preReviewId))
                .orElseThrow(() -> new ResourceNotFoundException("预审报告不存在: " + preReviewId));
    }
}
