package com.tcs.bank.customer.domain.model;

import com.tcs.bank.customer.domain.exception.InvalidCustomerDataException;

import java.util.UUID;

public final class Customer extends Person {

    private final UUID customerIdentifier;
    private String passwordHash;
    private CustomerStatus status;
    private final Long version;

    private Customer(
            UUID id,
            UUID customerIdentifier,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash,
            CustomerStatus status,
            Long version
    ) {
        super(id, name, gender, age, identification, address, phone);
        this.customerIdentifier = requireId("customerIdentifier", customerIdentifier);
        this.passwordHash = requireText("passwordHash", passwordHash, 100);
        this.status = requireStatus(status);
        this.version = version;
    }

    public static Customer register(
            UUID id,
            UUID customerIdentifier,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash
    ) {
        return new Customer(
                id,
                customerIdentifier,
                name,
                gender,
                age,
                identification,
                address,
                phone,
                passwordHash,
                CustomerStatus.ACTIVE,
                null
        );
    }

    public static Customer reconstitute(
            UUID id,
            UUID customerIdentifier,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String passwordHash,
            CustomerStatus status,
            Long version
    ) {
        return new Customer(
                id,
                customerIdentifier,
                name,
                gender,
                age,
                identification,
                address,
                phone,
                passwordHash,
                status,
                version
        );
    }

    public UUID customerIdentifier() {
        return customerIdentifier;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public CustomerStatus status() {
        return status;
    }

    public Long version() {
        return version;
    }

    public void updatePersonalDetails(
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String newPasswordHash
    ) {
        replacePersonalData(name, gender, age, identification, address, phone);
        if (newPasswordHash != null) {
            passwordHash = requireText("passwordHash", newPasswordHash, 100);
        }
    }

    public void deactivate() {
        status = CustomerStatus.INACTIVE;
    }

    private static CustomerStatus requireStatus(CustomerStatus value) {
        if (value == null) {
            throw new InvalidCustomerDataException("status is required.");
        }
        return value;
    }
}
