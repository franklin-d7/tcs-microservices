package com.tcs.bank.account.domain.exception;

public final class InsufficientFundsException extends DomainException {

    public InsufficientFundsException() {
        super("INSUFFICIENT_FUNDS", "Saldo no disponible");
    }
}
