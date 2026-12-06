package com.example.erp.domain.expense.preview;

/**
 * 费用预审风险等级。
 *
 * 建模要点：等级是【有序枚举】而不是字符串。
 * 模型可以给每条 finding 标注等级，但整张报告的等级由领域计算
 * （取所有 finding 的最高等级，见 {@link ExpensePreReview#generate}），
 * 这样即使模型"自评低风险"，也不会把明显的问题压下去。
 */
public enum RiskSeverity {

    LOW("低", 1),
    MEDIUM("中", 2),
    HIGH("高", 3);

    private final String description;
    private final int level;

    RiskSeverity(String description, int level) {
        this.description = description;
        this.level = level;
    }

    public String getDescription() {
        return description;
    }

    /** 数值越大风险越高：聚合据此求最大值，不依赖模型自评。 */
    public int level() {
        return level;
    }

    public boolean isHigherThan(RiskSeverity other) {
        return other != null && this.level > other.level;
    }
}
