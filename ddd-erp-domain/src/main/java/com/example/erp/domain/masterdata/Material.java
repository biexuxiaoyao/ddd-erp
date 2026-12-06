package com.example.erp.domain.masterdata;

import com.example.erp.domain.shared.DomainException;

import java.math.BigDecimal;

/**
 * 物料主数据——【刻意不做领域建模】的示范（建模决策表见 README）。
 *
 * 为什么不用聚合/值对象？
 * 1. 主数据是"数据密集 + 规则稀疏"：字段多、行为少、无复杂不变量；
 * 2. 用充血聚合建模只会得到一堆 getter/setter 的"假聚合"，徒增复杂度；
 * 3. 采用【简单实体 + 应用服务事务脚本】（贫血 + Service），是这类场景的合理选择。
 *
 * 教学要点：DDD 不是宗教。识别"哪里值得建模"和"哪里不值得"同样重要。
 */
public class Material {

    private String materialId;
    private String name;
    private String category;
    private String unit;
    private BigDecimal referencePrice; // 参考采购价（仅展示用，不承担业务规则）

    public Material(String materialId, String name, String category, String unit, BigDecimal referencePrice) {
        if (materialId == null || materialId.isBlank()) {
            throw new DomainException("物料编码不能为空");
        }
        this.materialId = materialId;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.referencePrice = referencePrice;
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new DomainException("物料名称不能为空");
        }
        this.name = newName;
    }

    public String getMaterialId() { return materialId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
    public BigDecimal getReferencePrice() { return referencePrice; }
}
