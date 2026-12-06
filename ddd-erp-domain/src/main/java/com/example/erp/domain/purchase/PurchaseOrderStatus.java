package com.example.erp.domain.purchase;

/** 采购订单状态机：草稿 → 已提交 → (部分收货) → 完成收货 → 关闭。 */
public enum PurchaseOrderStatus {

    DRAFT("草稿"),
    SUBMITTED("已提交"),
    PARTIAL_RECEIVED("部分收货"),
    COMPLETED("收货完成"),
    CLOSED("已关闭");

    private final String description;

    PurchaseOrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /** 可收货的状态：已提交或部分收货。 */
    public boolean canReceive() {
        return this == SUBMITTED || this == PARTIAL_RECEIVED;
    }
}
