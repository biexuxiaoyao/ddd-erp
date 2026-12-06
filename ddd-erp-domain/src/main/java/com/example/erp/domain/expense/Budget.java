package com.example.erp.domain.expense;

import com.example.erp.domain.shared.AggregateRoot;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 预算聚合根（费控核心）。
 *
 * DDD 要点：
 * 1. 标识 = (组织, 费用类别, 期间)；核心不变量：occupied + used <= total；
 * 2. 三阶段模型：审批通过"占用(occupied)" → 报销过账"消耗(used)" → 驳回/取消"释放"；
 * 3. 占用明细 (requestNo, amount) 持久在聚合内——同一申请重复审批不会重复占用（幂等）。
 */
@Getter
public class Budget extends AggregateRoot<String> {

    /** 占用明细（聚合内实体，局部标识=申请单号）。 */
    @Getter
    public static class Occupation extends com.example.erp.domain.shared.Entity<String> {
        private final String requestNo;
        private final Money amount;

        Occupation(String requestNo, Money amount) {
            this.requestNo = requestNo;
            this.amount = amount;
        }

        public static Budget open(String orgId, String categoryCode, String period, Money totalAmount) {
        return new Budget(orgId, categoryCode, period, totalAmount);
    }

    /** 仅供基础设施层重建聚合使用。 */
        public static Occupation reconstitute(String requestNo, Money amount) {
            return new Occupation(requestNo, amount);
        }

        @Override
        public String getId() {
            return requestNo;
        }
    }

    private final String orgId;
    private final String categoryCode;
    private final String period;
    private final Money totalAmount;
    private Money occupied;
    private Money used;
    private final List<Occupation> occupations = new ArrayList<>();

    Budget(String orgId, String categoryCode, String period, Money totalAmount) {
        Objects.requireNonNull(orgId, "组织不能为空");
        Objects.requireNonNull(categoryCode, "费用类别不能为空");
        Objects.requireNonNull(period, "期间不能为空");
        Objects.requireNonNull(totalAmount, "预算总额不能为空");
        this.orgId = orgId;
        this.categoryCode = categoryCode;
        this.period = period;
        this.totalAmount = totalAmount;
        this.occupied = Money.zero();
        this.used = Money.zero();
    }

    public static Budget open(String orgId, String categoryCode, String period, Money totalAmount) {
        return new Budget(orgId, categoryCode, period, totalAmount);
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static Budget reconstitute(String orgId, String categoryCode, String period,
                                      Money totalAmount, Money occupied, Money used, List<Occupation> occupations) {
        Budget budget = new Budget(orgId, categoryCode, period, totalAmount);
        budget.occupied = occupied;
        budget.used = used;
        budget.occupations.addAll(occupations);
        return budget;
    }

    public Money available() {
        return totalAmount.subtract(occupied).subtract(used);
    }

    public Optional<Occupation> occupationOf(String requestNo) {
        return occupations.stream().filter(o -> o.getRequestNo().equals(requestNo)).findFirst();
    }

    /** 审批通过 → 占用预算（幂等：同一申请单重复审批只占用一次）。 */
    public void occupy(String requestNo, Money amount) {
        if (occupationOf(requestNo).isPresent()) {
            return;
        }
        if (amount.isGreaterThan(available())) {
            throw new BudgetExceededException(orgId, categoryCode, period, available().toString(), amount.toString());
        }
        this.occupied = this.occupied.add(amount);
        this.occupations.add(new Occupation(requestNo, amount));
    }

    /** 报销过账 → 占用转为已使用。 */
    public void consume(String requestNo) {
        Occupation occupation = occupationOf(requestNo)
                .orElseThrow(() -> new DomainException("申请单[" + requestNo + "]未占用预算，无法消耗"));
        this.occupied = this.occupied.subtract(occupation.getAmount());
        this.used = this.used.add(occupation.getAmount());
        this.occupations.remove(occupation);
    }

    /** 驳回/取消 → 释放占用。 */
    public void release(String requestNo) {
        Occupation occupation = occupationOf(requestNo).orElse(null);
        if (occupation == null) {
            return;
        }
        this.occupied = this.occupied.subtract(occupation.getAmount());
        this.occupations.remove(occupation);
    }

    @Override
    public String getId() {
        return orgId + "/" + categoryCode + "/" + period;
    }
}
