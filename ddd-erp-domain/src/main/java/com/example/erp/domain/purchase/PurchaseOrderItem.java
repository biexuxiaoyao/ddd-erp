package com.example.erp.domain.purchase;

import com.example.erp.domain.shared.Entity;
import com.example.erp.domain.shared.model.Money;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 采购订单行（聚合内实体，局部标识=物料编码）。
 * 金额口径：price 为【不含税】单价；价税合计 = 不含税金额 × (1 + 税率)。
 */
@Getter
public class PurchaseOrderItem extends Entity<String> {

    private final String materialId;
    private final String materialName;
    private final int quantity;
    private final Money price;
    private final BigDecimal taxRate;
    private int receivedQuantity;

    PurchaseOrderItem(String materialId, String materialName, int quantity, Money price, BigDecimal taxRate) {
        this.materialId = materialId;
        this.materialName = materialName;
        this.quantity = quantity;
        this.price = price;
        this.taxRate = taxRate;
    }

    /** 仅供基础设施层重建聚合使用。 */
    public static PurchaseOrderItem reconstitute(String materialId, String materialName, int quantity,
                                                 Money price, BigDecimal taxRate, int receivedQuantity) {
        PurchaseOrderItem item = new PurchaseOrderItem(materialId, materialName, quantity, price, taxRate);
        item.receivedQuantity = receivedQuantity;
        return item;
    }

    public Money netAmount() {
        return price.multiply(quantity);
    }

    /** 价税合计 = 不含税金额 + 税额（税额按行计算并保留两位）。 */
    public Money taxAmount() {
        return new Money(netAmount().amount().multiply(taxRate).setScale(2, RoundingMode.HALF_UP));
    }

    public Money grossAmount() {
        return netAmount().add(taxAmount());
    }

    public int remainingQuantity() {
        return quantity - receivedQuantity;
    }

    void receive(int quantity) {
        if (quantity <= 0 || quantity > remainingQuantity()) {
            throw new com.example.erp.domain.shared.DomainException(
                    "收货数量非法：剩余可收" + remainingQuantity() + "，本次" + quantity);
        }
        this.receivedQuantity += quantity;
    }

    boolean fullyReceived() {
        return receivedQuantity >= quantity;
    }

    @Override
    public String getId() {
        return materialId;
    }
}
