package com.example.erp.domain.purchase;

import com.example.erp.domain.shared.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 采购订单聚合测试：状态机、超收守卫、价税计算、收货事件。 */
class PurchaseOrderTest {

    private PurchaseOrder order() {
        PurchaseOrder order = new PurchaseOrder("PO-1", "S1", "WH01", LocalDate.now());
        order.addItem("M1", "笔记本电脑", 10, Money.ofYuan("4000"), new BigDecimal("0.13"));
        return order;
    }

    @Test
    void 草稿必须提交后才能收货() {
        PurchaseOrder order = order();
        assertThrows(com.example.erp.domain.shared.DomainException.class,
                () -> order.receive("RC-1", "M1", 10));
    }

    @Test
    void 收货数量不可超订购量() {
        PurchaseOrder order = order();
        order.submit();
        assertThrows(com.example.erp.domain.shared.DomainException.class,
                () -> order.receive("RC-1", "M1", 11));
    }

    @Test
    void 全部收货后订单完成并发事件() {
        PurchaseOrder order = order();
        order.submit();
        order.receive("RC-1", "M1", 10);
        assertEquals(PurchaseOrderStatus.COMPLETED, order.getStatus());
        var events = order.pullDomainEvents();
        assertEquals(1, events.size());
        var event = (com.example.erp.domain.purchase.event.PurchaseReceivedEvent) events.get(0);
        assertEquals(Money.ofYuan("40000.00"), event.getNetAmount());
        assertEquals(Money.ofYuan("5200.00"), event.getTaxAmount());
        assertTrue(event.getNetAmount().add(event.getTaxAmount()).amount()
                .compareTo(new java.math.BigDecimal("45200")) == 0);
    }

    @Test
    void 价税合计计算正确() {
        PurchaseOrderItem item = new PurchaseOrderItem("M1", "笔记本电脑", 10,
                Money.ofYuan("4000"), new BigDecimal("0.13"));
        assertEquals(Money.ofYuan("40000.00"), item.netAmount());
        assertEquals(Money.ofYuan("5200.00"), item.taxAmount());
        assertEquals(Money.ofYuan("45200.00"), item.grossAmount());
    }
}
