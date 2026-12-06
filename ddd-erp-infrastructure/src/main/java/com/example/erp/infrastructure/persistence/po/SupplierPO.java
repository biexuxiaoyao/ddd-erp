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
@Table(name = "t_supplier")
public class SupplierPO {

    @Id
    @Column(name = "supplier_id", length = 32)
    private String supplierId;

    @Column(length = 128)
    private String name;

    @Column(name = "tax_no", length = 32)
    private String taxNo;

    @Column(length = 64)
    private String contact;
}
