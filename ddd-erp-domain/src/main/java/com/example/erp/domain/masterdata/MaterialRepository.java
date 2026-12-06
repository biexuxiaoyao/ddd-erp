package com.example.erp.domain.masterdata;

import java.util.List;
import java.util.Optional;

/** 主数据仓储接口（仍遵循依赖倒置，但实体本身是贫血的）。 */
public interface MaterialRepository {

    void save(Material material);

    Optional<Material> find(String materialId);

    List<Material> findAll();
}
