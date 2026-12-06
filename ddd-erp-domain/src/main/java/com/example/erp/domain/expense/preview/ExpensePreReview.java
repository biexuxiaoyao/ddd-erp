package com.example.erp.domain.expense.preview;

import com.example.erp.domain.expense.preview.event.PreReviewAcceptedEvent;
import com.example.erp.domain.expense.preview.event.PreReviewGeneratedEvent;
import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import lombok.Getter;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 费用报销 AI 预审报告聚合根（写路径，但【人类决策】）。
 *
 * 业务定位：报销单提交后，AI 生成一份风险预审报告给财务参考；
 * 财务可以采纳（ACCEPTED）或忽略（DISMISSED），但【报销单状态不受影响】。
 *
 * 刻意的设计约束（面试可讲）：
 * 1. 本聚合【不提供 approveExpense()/autoApprove() 之类的方法】——
 *    AI 只能产出建议，报销审批必须走 ExpenseRequest 原有的人工状态机；
 *    领域模型层面就杜绝"AI 直接批钱"的可能性，而不是靠调用方自觉；
 * 2. overallRisk 【不接受模型自评】，由 findings 的最高等级计算：
 *    模型天然倾向给出乐观结论，领域必须用可验证的证据重新定级；
 * 3. 预审报告是独立聚合：生成/采纳只改本聚合，不与其他聚合产生
 *    "一次事务改两个聚合"的耦合。
 *
 * 为什么是聚合根而不是值对象？
 * 它有标识、有状态机（GENERATED → ACCEPTED/DISMISSED）、有审计字段（reviewer/comment），
 * 生命周期独立于报销单，因此是实体聚合，而不是一次性的 AI 输出。
 */
@Getter
public class ExpensePreReview extends AggregateRoot<PreReviewId> {

    /** 低于该置信度直接拒绝生成：宁可让财务自己看单据，也不让弱结果进入工作台。 */
    public static final double MIN_CONFIDENCE = 0.6;

    /** 一份预审最多 5 条结论：超过说明模型在发散，结论不可用。 */
    public static final int MAX_FINDINGS = 5;

    private final PreReviewId id;
    private final String expenseId;
    private final List<PreReviewFinding> findings;
    /** 领域计算出的整体风险（最高等级），不是模型自评值。 */
    private final RiskSeverity overallRisk;
    private final String model;
    private final double confidence;
    private final Instant createdAt;
    private PreReviewStatus status;
    private String reviewer;
    /** 采纳备注或忽略原因（同一字段承载，按状态区分语义）。 */
    private String comment;

    private ExpensePreReview(PreReviewId id, String expenseId, List<PreReviewFinding> findings,
                             RiskSeverity overallRisk, String model, double confidence,
                             PreReviewStatus status, String reviewer, String comment, Instant createdAt) {
        this.id = id;
        this.expenseId = expenseId;
        this.findings = List.copyOf(findings);
        this.overallRisk = overallRisk;
        this.model = model;
        this.confidence = confidence;
        this.status = status;
        this.reviewer = reviewer;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    /**
     * 工厂：生成一份待财务确认的预审报告，并登记"预审已生成"事件。
     * 注意 overallRisk 完全由 findings 推导，方法签名里根本不给模型自评值留位置。
     */
    public static ExpensePreReview generate(String expenseId, List<PreReviewFinding> findings,
                                            String model, double confidence) {
        if (expenseId == null || expenseId.isBlank()) {
            throw new DomainException("报销单号不能为空");
        }
        if (findings == null) {
            throw new DomainException("预审结论列表不能为空（无风险时请传空列表）");
        }
        if (findings.size() > MAX_FINDINGS) {
            throw new DomainException("预审结论不能超过 " + MAX_FINDINGS + " 条，实际 " + findings.size());
        }
        if (findings.stream().anyMatch(Objects::isNull)) {
            throw new DomainException("预审结论中不允许出现空条目");
        }
        // 值对象已保证证据非空，这里再做一次聚合级防御，避免反序列化等路径绕过值对象
        Optional<PreReviewFinding> evidenceMissing = findings.stream()
                .filter(f -> f.evidence() == null || f.evidence().isBlank())
                .findFirst();
        if (evidenceMissing.isPresent()) {
            throw new DomainException("预审结论必须携带证据，AI 不得只给结论");
        }
        if (confidence < 0 || confidence > 1) {
            throw new DomainException("置信度必须在 0~1 之间: " + confidence);
        }
        if (confidence < MIN_CONFIDENCE) {
            throw new DomainException("AI 预审置信度不足（" + confidence + " < " + MIN_CONFIDENCE
                    + "），请人工审核或重新生成");
        }

        RiskSeverity overallRisk = highestRisk(findings);
        ExpensePreReview preReview = new ExpensePreReview(PreReviewId.generate(), expenseId,
                findings, overallRisk, model, confidence, PreReviewStatus.GENERATED,
                null, null, Instant.now());
        preReview.registerEvent(new PreReviewGeneratedEvent(preReview.id.value(), expenseId,
                overallRisk, findings.size(), model, confidence));
        return preReview;
    }

    /** 仅供仓储重建使用。 */
    public static ExpensePreReview reconstitute(PreReviewId id, String expenseId,
                                                List<PreReviewFinding> findings, RiskSeverity overallRisk,
                                                String model, double confidence, PreReviewStatus status,
                                                String reviewer, String comment, Instant createdAt) {
        return new ExpensePreReview(id, expenseId, findings, overallRisk, model, confidence,
                status, reviewer, comment, createdAt);
    }

    /** 财务采纳预审建议：只改预审报告，不发任何"批准报销"的事件。 */
    public void accept(String reviewer, String comment) {
        requireGenerated();
        requireReviewer(reviewer);
        this.status = PreReviewStatus.ACCEPTED;
        this.reviewer = reviewer;
        this.comment = comment;
        registerEvent(new PreReviewAcceptedEvent(id.value(), expenseId, reviewer, overallRisk));
    }

    /** 财务忽略预审建议：必须记录原因，用于评估 AI 质量与迭代提示词。 */
    public void dismiss(String reviewer, String reason) {
        requireGenerated();
        requireReviewer(reviewer);
        if (reason == null || reason.isBlank()) {
            throw new DomainException("忽略预审的原因不能为空");
        }
        this.status = PreReviewStatus.DISMISSED;
        this.reviewer = reviewer;
        this.comment = reason;
    }

    /** 预审结论是否提示高风险（供财务工作台排序，不触发任何自动动作）。 */
    public boolean isHighRisk() {
        return overallRisk == RiskSeverity.HIGH;
    }

    private static RiskSeverity highestRisk(List<PreReviewFinding> findings) {
        return findings.stream()
                .map(PreReviewFinding::severity)
                .max(Comparator.comparingInt(RiskSeverity::level))
                .orElse(RiskSeverity.LOW);
    }

    private void requireGenerated() {
        if (status != PreReviewStatus.GENERATED) {
            throw new DomainException("预审报告当前状态为[" + status.getDescription() + "]，不能重复处理");
        }
    }

    private void requireReviewer(String reviewer) {
        if (reviewer == null || reviewer.isBlank()) {
            throw new DomainException("处理人不能为空");
        }
    }

    @Override
    public PreReviewId getId() {
        return id;
    }
}
