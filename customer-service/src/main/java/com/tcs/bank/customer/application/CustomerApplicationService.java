package com.tcs.bank.customer.application;

import com.tcs.bank.customer.domain.exception.CustomerNotFoundException;
import com.tcs.bank.customer.domain.exception.DuplicateIdentificationException;
import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.domain.repository.CustomerRepository;
import com.tcs.bank.customer.domain.security.BCryptPasswordPolicy;
import com.tcs.bank.customer.messaging.outbox.CustomerOutbox;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CustomerApplicationService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final CustomerOutbox customerOutbox;

    public CustomerApplicationService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            CustomerOutbox customerOutbox
    ) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.customerOutbox = customerOutbox;
    }

    public CustomerResult create(CreateCustomerCommand command) {
        var identification = normalizeIdentification(command.identification());
        if (customerRepository.identificationExists(identification)) {
            throw new DuplicateIdentificationException();
        }

        var customer = Customer.register(
                UUID.randomUUID(),
                UUID.randomUUID(),
                command.name(),
                command.gender(),
                command.age(),
                identification,
                command.address(),
                command.phone(),
                encodePassword(command.rawPassword())
        );
        var persistedCustomer = customerRepository.save(customer);
        customerOutbox.append(persistedCustomer);
        return CustomerResult.from(persistedCustomer);
    }

    @Transactional(readOnly = true)
    public CustomerResult getById(UUID customerId) {
        return CustomerResult.from(requiredCustomer(customerId));
    }

    @Transactional(readOnly = true)
    public List<CustomerResult> list() {
        return customerRepository.findAll().stream()
                .map(CustomerResult::from)
                .toList();
    }

    public CustomerResult update(UUID customerId, UpdateCustomerCommand command) {
        var customer = requiredCustomer(customerId);
        var identification = normalizeIdentification(command.identification());
        if (!customer.identification().equals(identification)
                && customerRepository.identificationExistsForAnotherCustomer(identification, customerId)) {
            throw new DuplicateIdentificationException();
        }

        var newPasswordHash = command.rawPassword() == null ? null : encodePassword(command.rawPassword());
        customer.updatePersonalDetails(
                command.name(),
                command.gender(),
                command.age(),
                identification,
                command.address(),
                command.phone(),
                newPasswordHash
        );
        var persistedCustomer = customerRepository.save(customer);
        customerOutbox.append(persistedCustomer);
        return CustomerResult.from(persistedCustomer);
    }

    public void deactivate(UUID customerId) {
        var customer = requiredCustomer(customerId);
        customer.deactivate();
        var persistedCustomer = customerRepository.save(customer);
        customerOutbox.append(persistedCustomer);
    }

    private Customer requiredCustomer(UUID customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }

    private String normalizeIdentification(String identification) {
        return identification == null ? null : identification.trim();
    }

    private String encodePassword(String rawPassword) {
        BCryptPasswordPolicy.validate(rawPassword);
        return passwordEncoder.encode(rawPassword);
    }
}
