package com.example.erp.domain.expense;

/**
 * 预算领域服务：封装"查找预算聚合 → 执行动作 → 保存"的跨聚合入口，
 * 让事件监听器/应用服务不必关心预算聚合的定位细节。
 */
public class BudgetDomainService {

    private final BudgetRepository repository;

    public BudgetDomainService(BudgetRepository repository) {
        this.repository = repository;
    }

    public void occupy(String orgId, String categoryCode, String period, String requestNo, com.example.erp.domain.shared.model.Money amount) {
        Budget budget = load(orgId, categoryCode, period);
        budget.occupy(requestNo, amount);
        repository.save(budget);
    }

    public void consume(String orgId, String categoryCode, String period, String requestNo) {
        Budget budget = load(orgId, categoryCode, period);
        budget.consume(requestNo);
        repository.save(budget);
    }

    public void release(String orgId, String categoryCode, String period, String requestNo) {
        repository.find(orgId, categoryCode, period).ifPresent(budget -> {
            budget.release(requestNo);
            repository.save(budget);
        });
    }

    private Budget load(String orgId, String categoryCode, String period) {
        return repository.find(orgId, categoryCode, period)
                .orElseThrow(() -> new com.example.erp.domain.shared.ResourceNotFoundException(
                        "预算不存在: " + orgId + "/" + categoryCode + "/" + period));
    }
}
