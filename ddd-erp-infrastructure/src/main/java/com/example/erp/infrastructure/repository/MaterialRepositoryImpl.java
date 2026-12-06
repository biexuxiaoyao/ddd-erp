package com.example.erp.infrastructure.repository;

import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.MaterialRepository;
import com.example.erp.infrastructure.persistence.jpa.MaterialJpaRepository;
import com.example.erp.infrastructure.persistence.po.MaterialPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** 主数据仓储实现（简单实体直接互转，无需 Converter）。 */
@Repository
@RequiredArgsConstructor
public class MaterialRepositoryImpl implements MaterialRepository {

    private final MaterialJpaRepository jpa;

    @Override
    public void save(Material material) {
        MaterialPO po = jpa.findById(material.getMaterialId()).orElseGet(MaterialPO::new);
        po.setMaterialId(material.getMaterialId());
        po.setName(material.getName());
        po.setCategory(material.getCategory());
        po.setUnit(material.getUnit());
        po.setReferencePrice(material.getReferencePrice());
        jpa.save(po);
    }

    @Override
    public Optional<Material> find(String materialId) {
        return jpa.findById(materialId).map(po -> new Material(po.getMaterialId(), po.getName(),
                po.getCategory(), po.getUnit(), po.getReferencePrice()));
    }

    @Override
    public List<Material> findAll() {
        return jpa.findAll().stream().map(po -> new Material(po.getMaterialId(), po.getName(),
                po.getCategory(), po.getUnit(), po.getReferencePrice())).toList();
    }
}
