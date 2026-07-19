package com.tcs.bank.customer.persistence;

import com.tcs.bank.customer.domain.exception.DuplicateIdentificationException;
import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.domain.repository.CustomerRepository;
import com.tcs.bank.customer.persistence.repository.CustomerJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerPersistenceAdapter implements CustomerRepository {

    private final CustomerJpaRepository customerJpaRepository;
    private final CustomerEntityMapper customerEntityMapper;

    public CustomerPersistenceAdapter(
            CustomerJpaRepository customerJpaRepository,
            CustomerEntityMapper customerEntityMapper
    ) {
        this.customerJpaRepository = customerJpaRepository;
        this.customerEntityMapper = customerEntityMapper;
    }

    @Override
    public Customer save(Customer customer) {
        try {
            var entity = customerJpaRepository.saveAndFlush(customerEntityMapper.toEntity(customer));
            return customerEntityMapper.toDomain(entity);
        } catch (DataIntegrityViolationException exception) {
            // The database constraint closes the race left by the application-level pre-check.
            throw new DuplicateIdentificationException(exception);
        }
    }

    @Override
    public Optional<Customer> findById(UUID id) {
        return customerJpaRepository.findById(id).map(customerEntityMapper::toDomain);
    }

    @Override
    public List<Customer> findAll() {
        return customerJpaRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(customerEntityMapper::toDomain)
                .toList();
    }

    @Override
    public boolean identificationExists(String identification) {
        return customerJpaRepository.existsByIdentification(identification);
    }

    @Override
    public boolean identificationExistsForAnotherCustomer(String identification, UUID customerId) {
        return customerJpaRepository.existsByIdentificationAndIdNot(identification, customerId);
    }
}
