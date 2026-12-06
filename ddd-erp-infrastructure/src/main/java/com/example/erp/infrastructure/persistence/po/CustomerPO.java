package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_customer")
public class CustomerPO {

    @Id
    @Column(name = "customer_id", length = 32)
    private String customerId;

    @Column(length = 128)
    private String name;

    @Column(name = "tax_no", length = 32)
    private String taxNo;

    @Column(length = 64)
    private String contact;
}
