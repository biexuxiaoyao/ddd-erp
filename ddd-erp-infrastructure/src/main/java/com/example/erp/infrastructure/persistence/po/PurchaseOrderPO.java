package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.purchase.PurchaseOrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_purchase_order")
public class PurchaseOrderPO {

    @Id
    @Column(name = "order_no", length = 32)
    private String orderNo;

    @Column(name = "supplier_id", length = 32)
    private String supplierId;

    @Column(name = "warehouse_id", length = 32)
    private String warehouseId;

    @Column(name = "order_date")
    private LocalDate orderDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private PurchaseOrderStatus status;

    @Column(length = 255)
    private String remark;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PurchaseOrderItemPO> items = new ArrayList<>();
}
