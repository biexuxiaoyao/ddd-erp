package com.example.erp.domain.sales;

import com.example.erp.domain.shared.Entity;
import com.example.erp.domain.shared.DomainException;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 销售订单行：price 为不含税售价；发货量守卫不可超卖。 */
@Getter
public class SalesOrderItem extends Entity<String> {

    private final String materialId;
    private final String materialName;
    private final int quantity;
    private final Money price;
    private final BigDecimal taxRate;
    private int shippedQuantity;

    SalesOrderItem(String materialId, String materialName, int quantity, Money price, BigDecimal taxRate) {
        this.materialId = materialId;
        this.materialName = materialName;
        this.quantity = quantity;
        this.price = price;
        this.taxRate = taxRate;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static SalesOrderItem reconstitute(String materialId, String materialName, int quantity,
                                              Money price, BigDecimal taxRate, int shippedQuantity) {
        SalesOrderItem item = new SalesOrderItem(materialId, materialName, quantity, price, taxRate);
        item.shippedQuantity = shippedQuantity;
        return item;
    }

    public Money netAmount() {
        return price.multiply(quantity);
    }

    public Money taxAmount() {
        return new Money(netAmount().amount().multiply(taxRate).setScale(2, RoundingMode.HALF_UP));
    }

    public Money grossAmount() {
        return netAmount().add(taxAmount());
    }

    public int remainingQuantity() {
        return quantity - shippedQuantity;
    }

    void ship(int quantity) {
        if (quantity <= 0 || quantity > remainingQuantity()) {
            throw new DomainException("发货数量非法：剩余可发" + remainingQuantity() + "，本次" + quantity);
        }
        this.shippedQuantity += quantity;
    }

    boolean fullyShipped() {
        return shippedQuantity >= quantity;
    }

    @Override
    public String getId() {
        return materialId;
    }
}
