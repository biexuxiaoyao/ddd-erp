package com.example.erp.infrastructure.repository;

import com.example.erp.domain.masterdata.Supplier;
import com.example.erp.domain.masterdata.SupplierRepository;
import com.example.erp.infrastructure.persistence.jpa.SupplierJpaRepository;
import com.example.erp.infrastructure.persistence.po.SupplierPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class SupplierRepositoryImpl implements SupplierRepository {

    private final SupplierJpaRepository jpa;

    @Override
    public void save(Supplier supplier) {
        SupplierPO po = jpa.findById(supplier.getSupplierId()).orElseGet(SupplierPO::new);
        po.setSupplierId(supplier.getSupplierId());
        po.setName(supplier.getName());
        po.setTaxNo(supplier.getTaxNo());
        po.setContact(supplier.getContact());
        jpa.save(po);
    }

    @Override
    public Optional<Supplier> find(String supplierId) {
        return jpa.findById(supplierId).map(po -> new Supplier(po.getSupplierId(), po.getName(),
                po.getTaxNo(), po.getContact()));
    }

    @Override
    public List<Supplier> findAll() {
        return jpa.findAll().stream().map(po -> new Supplier(po.getSupplierId(), po.getName(),
                po.getTaxNo(), po.getContact())).toList();
    }
}
