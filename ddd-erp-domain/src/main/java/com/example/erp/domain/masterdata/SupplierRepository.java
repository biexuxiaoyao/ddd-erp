package com.example.erp.domain.masterdata;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository {

    void save(Supplier supplier);

    Optional<Supplier> find(String supplierId);

    List<Supplier> findAll();
}
