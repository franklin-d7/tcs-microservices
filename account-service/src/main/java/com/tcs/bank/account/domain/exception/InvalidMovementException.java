package com.tcs.bank.account.domain.exception;

public final class InvalidMovementException extends DomainException {

    public InvalidMovementException(String message) {
        super("INVALID_MOVEMENT", message);
    }
}
