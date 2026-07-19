package com.tcs.bank.customer.domain.exception;

public final class InvalidCustomerPasswordException extends DomainException {

    public InvalidCustomerPasswordException() {
        super("INVALID_CUSTOMER_PASSWORD", "Password must contain between 8 and 72 UTF-8 bytes.");
    }
}
