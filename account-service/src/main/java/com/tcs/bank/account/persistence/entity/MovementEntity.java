package com.tcs.bank.account.persistence.entity;

import com.tcs.bank.account.domain.model.MovementKind;
import com.tcs.bank.account.domain.model.MovementStatus;
import com.tcs.bank.account.domain.model.MovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movement")
public class MovementEntity {

    @Id
    private UUID id;

    @Column(name = "account_id", nullable = false, columnDefinition = "uuid")
    private UUID accountId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private MovementType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_kind", nullable = false, length = 20)
    private MovementKind kind;

    @Column(name = "value", nullable = false, precision = 19, scale = 2)
    private BigDecimal value;

    @Column(name = "resulting_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal resultingBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MovementStatus status;

    @Column(name = "reversal_of_movement_id", columnDefinition = "uuid")
    private UUID reversalOfMovementId;

    @Column(name = "reversal_movement_id", columnDefinition = "uuid")
    private UUID reversalMovementId;

    protected MovementEntity() {
    }

    public MovementEntity(
            UUID id,
            UUID accountId,
            Instant occurredAt,
            MovementType type,
            MovementKind kind,
            BigDecimal value,
            BigDecimal resultingBalance,
            MovementStatus status,
            UUID reversalOfMovementId,
            UUID reversalMovementId
    ) {
        this.id = id;
        this.accountId = accountId;
        this.occurredAt = occurredAt;
        this.type = type;
        this.kind = kind;
        this.value = value;
        this.resultingBalance = resultingBalance;
        this.status = status;
        this.reversalOfMovementId = reversalOfMovementId;
        this.reversalMovementId = reversalMovementId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public MovementType getType() {
        return type;
    }

    public MovementKind getKind() {
        return kind;
    }

    public BigDecimal getValue() {
        return value;
    }

    public BigDecimal getResultingBalance() {
        return resultingBalance;
    }

    public MovementStatus getStatus() {
        return status;
    }

    public UUID getReversalOfMovementId() {
        return reversalOfMovementId;
    }

    public UUID getReversalMovementId() {
        return reversalMovementId;
    }
}
