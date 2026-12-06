package com.example.erp.infrastructure.persistence.po;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 库存 PO（复合主键简化为 materialId@warehouseId 字符串主键）。 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "t_inventory")
public class InventoryPO {

    @Id
    @Column(name = "inv_key", length = 80)
    private String invKey;

    @Column(name = "material_id", length = 32)
    private String materialId;

    @Column(name = "warehouse_id", length = 32)
    private String warehouseId;

    private int onHand;

    private int reserved;
}
