package com.tcs.bank.account.domain.exception;

import java.util.UUID;

public final class AccountNotFoundException extends DomainException {

    public AccountNotFoundException(UUID accountId) {
        super("ACCOUNT_NOT_FOUND", "Account %s was not found.".formatted(accountId));
    }
}
