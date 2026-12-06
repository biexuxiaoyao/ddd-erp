package com.example.erp.application.masterdata;

import com.example.erp.domain.masterdata.Customer;
import com.example.erp.domain.masterdata.CustomerRepository;
import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.MaterialRepository;
import com.example.erp.domain.masterdata.Supplier;
import com.example.erp.domain.masterdata.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 主数据应用服务——【事务脚本】风格的示范（建模决策表）：
 * 主数据没有复杂领域规则，直接"校验 → 存取"，不强行套聚合。
 * 注意它依然遵循依赖倒置（仓储接口在领域层），只是模型简化。
 */
@Service
@RequiredArgsConstructor
public class MasterDataService {

    private final MaterialRepository materialRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;

    @Transactional
    public String saveMaterial(String materialId, String name, String category, String unit, String price) {
        Material material = new Material(materialId, name, category, unit, new BigDecimal(price));
        materialRepository.save(material);
        return material.getMaterialId();
    }

    @Transactional(readOnly = true)
    public List<Material> listMaterials() {
        return materialRepository.findAll();
    }

    @Transactional
    public String saveCustomer(String customerId, String name, String taxNo, String contact) {
        Customer customer = new Customer(customerId, name, taxNo, contact);
        customerRepository.save(customer);
        return customer.getCustomerId();
    }

    @Transactional(readOnly = true)
    public List<Customer> listCustomers() {
        return customerRepository.findAll();
    }

    @Transactional
    public String saveSupplier(String supplierId, String name, String taxNo, String contact) {
        Supplier supplier = new Supplier(supplierId, name, taxNo, contact);
        supplierRepository.save(supplier);
        return supplier.getSupplierId();
    }

    @Transactional(readOnly = true)
    public List<Supplier> listSuppliers() {
        return supplierRepository.findAll();
    }
}
