package com.tcs.bank.account.customerprojection.persistence;

import com.tcs.bank.account.customerprojection.CustomerProjectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_projection")
public class CustomerProjectionEntity {

    @Id
    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "identification", nullable = false, length = 64)
    private String identification;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CustomerProjectionStatus status;

    @Column(name = "aggregate_version", nullable = false)
    private long aggregateVersion;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerProjectionEntity() {
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    public String getIdentification() {
        return identification;
    }

    public CustomerProjectionStatus getStatus() {
        return status;
    }

    public long getAggregateVersion() {
        return aggregateVersion;
    }
}
