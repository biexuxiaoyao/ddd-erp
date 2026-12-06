package com.example.erp.domain.sales;

/** 销售订单状态机。 */
public enum SalesOrderStatus {

    DRAFT("草稿"),
    CONFIRMED("已确认"),
    PARTIAL_SHIPPED("部分发货"),
    COMPLETED("发货完成"),
    CLOSED("已关闭");

    private final String description;

    SalesOrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean canShip() {
        return this == CONFIRMED || this == PARTIAL_SHIPPED;
    }
}
