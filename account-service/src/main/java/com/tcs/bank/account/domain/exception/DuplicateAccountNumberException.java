package com.tcs.bank.account.domain.exception;

public final class DuplicateAccountNumberException extends DomainException {

    public DuplicateAccountNumberException() {
        super("ACCOUNT_NUMBER_ALREADY_EXISTS", "An account with the supplied account number already exists.");
    }

    public DuplicateAccountNumberException(Throwable cause) {
        super("ACCOUNT_NUMBER_ALREADY_EXISTS", "An account with the supplied account number already exists.", cause);
    }
}
