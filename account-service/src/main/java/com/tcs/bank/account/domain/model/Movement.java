package com.tcs.bank.account.domain.model;

import com.tcs.bank.account.domain.exception.InvalidMovementException;
import com.tcs.bank.account.domain.exception.MovementAlreadyReversedException;
import com.tcs.bank.account.domain.exception.OpeningMovementImmutableException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Movement {

    private final UUID id;
    private final UUID accountId;
    private final Instant occurredAt;
    private final MovementType type;
    private final MovementKind kind;
    private final BigDecimal value;
    private final BigDecimal resultingBalance;
    private MovementStatus status;
    private final UUID reversalOfMovementId;
    private UUID reversalMovementId;

    private Movement(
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
        this.id = requireIdentifier("id", id);
        this.accountId = requireIdentifier("accountId", accountId);
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt is required.");
        this.value = MonetaryAmounts.requireNonZeroMovementValue(value);
        this.type = Objects.requireNonNull(type, "type is required.");
        this.kind = Objects.requireNonNull(kind, "kind is required.");
        this.resultingBalance = MonetaryAmounts.requireNonNegativeBalance(resultingBalance, "resultingBalance");
        this.status = Objects.requireNonNull(status, "status is required.");
        this.reversalOfMovementId = reversalOfMovementId;
        this.reversalMovementId = reversalMovementId;
        validateTypeMatchesValue();
        validateReversalReferences();
    }

    public static Movement book(
            UUID id,
            UUID accountId,
            Instant occurredAt,
            MovementKind kind,
            BigDecimal value,
            BigDecimal resultingBalance,
            UUID reversalOfMovementId
    ) {
        return new Movement(
                id,
                accountId,
                occurredAt,
                typeFor(value),
                kind,
                value,
                resultingBalance,
                MovementStatus.BOOKED,
                reversalOfMovementId,
                null
        );
    }

    public static Movement reconstitute(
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
        return new Movement(
                id,
                accountId,
                occurredAt,
                type,
                kind,
                value,
                resultingBalance,
                status,
                reversalOfMovementId,
                reversalMovementId
        );
    }

    public UUID id() {
        return id;
    }

    public UUID accountId() {
        return accountId;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    public MovementType type() {
        return type;
    }

    public MovementKind kind() {
        return kind;
    }

    public BigDecimal value() {
        return value;
    }

    public BigDecimal resultingBalance() {
        return resultingBalance;
    }

    public MovementStatus status() {
        return status;
    }

    public UUID reversalOfMovementId() {
        return reversalOfMovementId;
    }

    public UUID reversalMovementId() {
        return reversalMovementId;
    }

    public void markReversed(UUID compensationMovementId) {
        assertCanBeReversed();
        reversalMovementId = requireIdentifier("compensationMovementId", compensationMovementId);
        status = MovementStatus.REVERSED;
    }

    public void assertCanBeReversed() {
        if (kind == MovementKind.OPENING) {
            throw new OpeningMovementImmutableException();
        }
        if (kind == MovementKind.REVERSAL || status == MovementStatus.REVERSED || reversalMovementId != null) {
            throw new MovementAlreadyReversedException(id);
        }
    }

    private void validateTypeMatchesValue() {
        if (type != typeFor(value)) {
            throw new InvalidMovementException("type must match the sign of value.");
        }
    }

    private void validateReversalReferences() {
        if (kind == MovementKind.REVERSAL && reversalOfMovementId == null) {
            throw new InvalidMovementException("a reversal movement must reference the movement it compensates.");
        }
        if (kind != MovementKind.REVERSAL && reversalOfMovementId != null) {
            throw new InvalidMovementException("only reversal movements may reference another movement.");
        }
        if (reversalOfMovementId != null && reversalOfMovementId.equals(id)) {
            throw new InvalidMovementException("a movement cannot reverse itself.");
        }
        if (reversalMovementId != null && reversalMovementId.equals(id)) {
            throw new InvalidMovementException("a movement cannot reference itself as a reversal.");
        }
    }

    private static MovementType typeFor(BigDecimal value) {
        return MonetaryAmounts.requireNonZeroMovementValue(value).signum() > 0
                ? MovementType.CREDIT
                : MovementType.DEBIT;
    }

    private static UUID requireIdentifier(String fieldName, UUID value) {
        if (value == null) {
            throw new InvalidMovementException("%s is required.".formatted(fieldName));
        }
        return value;
    }
}
