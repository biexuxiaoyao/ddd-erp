package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_material")
public class MaterialPO {

    @Id
    @Column(name = "material_id", length = 32)
    private String materialId;

    @Column(length = 128)
    private String name;

    @Column(length = 64)
    private String category;

    @Column(length = 16)
    private String unit;

    @Column(name = "reference_price", precision = 12, scale = 2)
    private BigDecimal referencePrice;
}
