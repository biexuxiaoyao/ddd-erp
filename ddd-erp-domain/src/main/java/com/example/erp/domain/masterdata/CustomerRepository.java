package com.example.erp.domain.masterdata;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

    void save(Customer customer);

    Optional<Customer> find(String customerId);

    List<Customer> findAll();
}
