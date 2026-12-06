package com.example.erp.infrastructure.repository;

import com.example.erp.domain.masterdata.Customer;
import com.example.erp.domain.masterdata.CustomerRepository;
import com.example.erp.infrastructure.persistence.jpa.CustomerJpaRepository;
import com.example.erp.infrastructure.persistence.po.CustomerPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CustomerRepositoryImpl implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    @Override
    public void save(Customer customer) {
        CustomerPO po = jpa.findById(customer.getCustomerId()).orElseGet(CustomerPO::new);
        po.setCustomerId(customer.getCustomerId());
        po.setName(customer.getName());
        po.setTaxNo(customer.getTaxNo());
        po.setContact(customer.getContact());
        jpa.save(po);
    }

    @Override
    public Optional<Customer> find(String customerId) {
        return jpa.findById(customerId).map(po -> new Customer(po.getCustomerId(), po.getName(),
                po.getTaxNo(), po.getContact()));
    }

    @Override
    public List<Customer> findAll() {
        return jpa.findAll().stream().map(po -> new Customer(po.getCustomerId(), po.getName(),
                po.getTaxNo(), po.getContact())).toList();
    }
}
