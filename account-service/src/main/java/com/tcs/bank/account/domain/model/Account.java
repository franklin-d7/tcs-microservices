package com.tcs.bank.account.domain.model;

import com.tcs.bank.account.domain.exception.AccountInactiveException;
import com.tcs.bank.account.domain.exception.InvalidAccountDataException;
import com.tcs.bank.account.domain.exception.InsufficientFundsException;
import com.tcs.bank.account.domain.exception.InvalidMovementException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Account {

    private final UUID id;
    private final UUID customerId;
    private String accountNumber;
    private AccountType accountType;
    private final BigDecimal initialBalance;
    private BigDecimal currentBalance;
    private AccountStatus status;
    private final Long version;

    private Account(
            UUID id,
            UUID customerId,
            String accountNumber,
            AccountType accountType,
            BigDecimal initialBalance,
            BigDecimal currentBalance,
            AccountStatus status,
            Long version
    ) {
        this.id = requireIdentifier("id", id);
        this.customerId = requireIdentifier("customerId", customerId);
        this.accountNumber = requireAccountNumber(accountNumber);
        this.accountType = Objects.requireNonNull(accountType, "accountType is required.");
        this.initialBalance = MonetaryAmounts.requireNonNegativeInitialBalance(initialBalance);
        this.currentBalance = MonetaryAmounts.requireNonNegativeBalance(currentBalance, "currentBalance");
        this.status = Objects.requireNonNull(status, "status is required.");
        this.version = version;
    }

    public static Account open(
            UUID id,
            UUID customerId,
            String accountNumber,
            AccountType accountType,
            BigDecimal initialBalance
    ) {
        return new Account(
                id,
                customerId,
                accountNumber,
                accountType,
                initialBalance,
                BigDecimal.ZERO,
                AccountStatus.ACTIVE,
                null
        );
    }

    public static Account reconstitute(
            UUID id,
            UUID customerId,
            String accountNumber,
            AccountType accountType,
            BigDecimal initialBalance,
            BigDecimal currentBalance,
            AccountStatus status,
            Long version
    ) {
        return new Account(
                id,
                customerId,
                accountNumber,
                accountType,
                initialBalance,
                currentBalance,
                status,
                version
        );
    }

    public UUID id() {
        return id;
    }

    public UUID customerId() {
        return customerId;
    }

    public String accountNumber() {
        return accountNumber;
    }

    public AccountType accountType() {
        return accountType;
    }

    public BigDecimal initialBalance() {
        return initialBalance;
    }

    public BigDecimal currentBalance() {
        return currentBalance;
    }

    public AccountStatus status() {
        return status;
    }

    public Long version() {
        return version;
    }

    public void updateDetails(String newAccountNumber, AccountType newAccountType) {
        accountNumber = requireAccountNumber(newAccountNumber);
        accountType = Objects.requireNonNull(newAccountType, "accountType is required.");
    }

    public void deactivate() {
        status = AccountStatus.INACTIVE;
    }

    public Movement recordOpeningMovement(UUID movementId, Instant occurredAt) {
        if (initialBalance.signum() == 0) {
            throw new InvalidMovementException("an opening movement requires a non-zero initial balance.");
        }
        return apply(movementId, occurredAt, MovementKind.OPENING, initialBalance, null, false);
    }

    public Movement recordMovement(UUID movementId, Instant occurredAt, BigDecimal value) {
        return apply(movementId, occurredAt, MovementKind.TRANSACTION, value, null, false);
    }

    public Movement reverseMovement(Movement original, UUID reversalMovementId, Instant occurredAt) {
        Objects.requireNonNull(original, "original movement is required.");
        if (!id.equals(original.accountId())) {
            throw new InvalidMovementException("the movement does not belong to this account.");
        }
        original.assertCanBeReversed();
        var compensation = apply(
                reversalMovementId,
                occurredAt,
                MovementKind.REVERSAL,
                original.value().negate(),
                original.id(),
                true
        );
        original.markReversed(compensation.id());
        return compensation;
    }

    private Movement apply(
            UUID movementId,
            Instant occurredAt,
            MovementKind kind,
            BigDecimal value,
            UUID reversalOfMovementId,
            boolean allowInactiveAccount
    ) {
        if (!allowInactiveAccount && status != AccountStatus.ACTIVE) {
            throw new AccountInactiveException();
        }
        var normalizedValue = MonetaryAmounts.requireNonZeroMovementValue(value);
        var nextBalance = MonetaryAmounts.normalizeBalance(currentBalance.add(normalizedValue));
        if (nextBalance.signum() < 0) {
            throw new InsufficientFundsException();
        }
        currentBalance = nextBalance;
        return Movement.book(
                movementId,
                id,
                occurredAt,
                kind,
                normalizedValue,
                nextBalance,
                reversalOfMovementId
        );
    }

    private static UUID requireIdentifier(String fieldName, UUID value) {
        if (value == null) {
            throw new InvalidAccountDataException("%s is required.".formatted(fieldName));
        }
        return value;
    }

    private static String requireAccountNumber(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidAccountDataException("accountNumber is required.");
        }
        var normalized = value.trim();
        if (normalized.length() > 64) {
            throw new InvalidAccountDataException("accountNumber must not exceed 64 characters.");
        }
        return normalized;
    }
}
