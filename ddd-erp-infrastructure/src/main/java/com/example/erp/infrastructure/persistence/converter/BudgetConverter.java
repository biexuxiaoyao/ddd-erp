package com.example.erp.infrastructure.persistence.converter;

import com.example.erp.domain.expense.Budget;
import com.example.erp.domain.shared.model.Money;
import com.example.erp.infrastructure.persistence.po.BudgetOccupationPO;
import com.example.erp.infrastructure.persistence.po.BudgetPO;

import java.util.ArrayList;

/** 预算聚合 ↔ PO 转换器（占用明细可变 → 全量同步）。 */
public final class BudgetConverter {

    private BudgetConverter() {
    }

    public static BudgetPO toPO(Budget budget) {
        BudgetPO po = new BudgetPO();
        po.setBudgetKey(budget.getId());
        copyScalars(budget, po);
        po.setOccupations(new ArrayList<>(budget.getOccupations().stream()
                .map(o -> toOccupationPO(o, po)).toList()));
        return po;
    }

    public static void copy(Budget source, BudgetPO target) {
        copyScalars(source, target);
        target.getOccupations().clear();
        target.getOccupations().addAll(source.getOccupations().stream()
                .map(o -> toOccupationPO(o, target)).toList());
    }

    public static Budget toAggregate(BudgetPO po) {
        var occupations = po.getOccupations().stream()
                .map(o -> Budget.Occupation.reconstitute(o.getRequestNo(), Money.of(o.getAmount())))
                .toList();
        return Budget.reconstitute(po.getOrgId(), po.getCategoryCode(), po.getPeriod(),
                Money.of(po.getTotalAmount()), Money.of(po.getOccupied()), Money.of(po.getUsed()), occupations);
    }

    private static void copyScalars(Budget budget, BudgetPO po) {
        po.setOrgId(budget.getOrgId());
        po.setCategoryCode(budget.getCategoryCode());
        po.setPeriod(budget.getPeriod());
        po.setTotalAmount(budget.getTotalAmount().amount());
        po.setOccupied(budget.getOccupied().amount());
        po.setUsed(budget.getUsed().amount());
    }

    private static BudgetOccupationPO toOccupationPO(Budget.Occupation occupation, BudgetPO po) {
        BudgetOccupationPO occupationPO = new BudgetOccupationPO();
        occupationPO.setRequestNo(occupation.getRequestNo());
        occupationPO.setAmount(occupation.getAmount().amount());
        occupationPO.setBudget(po);
        return occupationPO;
    }
}
