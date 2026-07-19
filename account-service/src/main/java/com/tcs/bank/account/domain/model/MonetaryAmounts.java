package com.tcs.bank.account.domain.model;

import com.tcs.bank.account.domain.exception.InvalidAccountDataException;
import com.tcs.bank.account.domain.exception.InvalidMovementException;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class MonetaryAmounts {

    private static final int SCALE = 2;
    private static final int MAXIMUM_PRECISION = 19;

    private MonetaryAmounts() {
    }

    static BigDecimal requireNonNegativeInitialBalance(BigDecimal value) {
        var normalized = normalize(value, true);
        if (normalized.signum() < 0) {
            throw new InvalidAccountDataException("initialBalance must not be negative.");
        }
        return normalized;
    }

    static BigDecimal requireNonNegativeBalance(BigDecimal value, String fieldName) {
        var normalized = normalize(value, true);
        if (normalized.signum() < 0) {
            throw new InvalidAccountDataException("%s must not be negative.".formatted(fieldName));
        }
        return normalized;
    }

    static BigDecimal requireNonZeroMovementValue(BigDecimal value) {
        var normalized = normalize(value, false);
        if (normalized.signum() == 0) {
            throw new InvalidMovementException("value must not be zero.");
        }
        return normalized;
    }

    static BigDecimal normalizeBalance(BigDecimal value) {
        return normalize(value, true);
    }

    private static BigDecimal normalize(BigDecimal value, boolean accountValue) {
        if (value == null) {
            if (accountValue) {
                throw new InvalidAccountDataException("balance is required.");
            }
            throw new InvalidMovementException("value is required.");
        }
        try {
            var normalized = value.setScale(SCALE, RoundingMode.UNNECESSARY);
            if (normalized.precision() > MAXIMUM_PRECISION) {
                throw invalidScaleOrPrecision(accountValue);
            }
            return normalized;
        } catch (ArithmeticException exception) {
            throw invalidScaleOrPrecision(accountValue);
        }
    }

    private static RuntimeException invalidScaleOrPrecision(boolean accountValue) {
        if (accountValue) {
            return new InvalidAccountDataException("balance must have at most 17 integer digits and 2 decimal places.");
        }
        return new InvalidMovementException("value must have at most 17 integer digits and 2 decimal places.");
    }
}
