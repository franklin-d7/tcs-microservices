package com.tcs.bank.account.domain.exception;

public final class InvalidAccountDataException extends DomainException {

    public InvalidAccountDataException(String message) {
        super("INVALID_ACCOUNT_DATA", message);
    }
}
