package com.example.erp.infrastructure.persistence.po;

import com.example.erp.domain.sales.SalesOrderStatus;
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
@Table(name = "t_sales_order")
public class SalesOrderPO {

    @Id
    @Column(name = "order_no", length = 32)
    private String orderNo;

    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(name = "warehouse_id", length = 32)
    private String warehouseId;

    @Column(name = "order_date")
    private LocalDate orderDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private SalesOrderStatus status;

    @Column(length = 255)
    private String remark;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<SalesOrderItemPO> items = new ArrayList<>();
}
