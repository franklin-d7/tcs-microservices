package com.tcs.bank.customer.persistence.entity;

import com.tcs.bank.customer.domain.model.CustomerStatus;
import com.tcs.bank.customer.domain.model.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "customer")
@PrimaryKeyJoinColumn(name = "id")
public class CustomerEntity extends PersonEntity {

    @Column(name = "customer_identifier", nullable = false, unique = true, updatable = false)
    private UUID customerIdentifier;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CustomerStatus status;

    protected CustomerEntity() {
    }

    public CustomerEntity(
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
        super(id, name, gender, age, identification, address, phone, version);
        this.customerIdentifier = customerIdentifier;
        this.passwordHash = passwordHash;
        this.status = status;
    }

    public UUID getCustomerIdentifier() {
        return customerIdentifier;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public CustomerStatus getStatus() {
        return status;
    }

}
