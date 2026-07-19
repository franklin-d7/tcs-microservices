package com.tcs.bank.account.domain.exception;

public final class AccountInactiveException extends DomainException {

    public AccountInactiveException() {
        super("ACCOUNT_INACTIVE", "The account is inactive.");
    }
}
