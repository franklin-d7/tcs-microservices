package com.tcs.bank.customer.domain.repository;

import com.tcs.bank.customer.domain.model.Customer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

    Customer save(Customer customer);

    Optional<Customer> findById(UUID id);

    List<Customer> findAll();

    boolean identificationExists(String identification);

    boolean identificationExistsForAnotherCustomer(String identification, UUID customerId);
}
