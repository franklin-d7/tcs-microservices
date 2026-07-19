package com.tcs.bank.customer.domain.exception;

public final class DuplicateIdentificationException extends DomainException {

    public DuplicateIdentificationException() {
        super("CUSTOMER_IDENTIFICATION_ALREADY_EXISTS", "A customer with the supplied identification already exists.");
    }

    public DuplicateIdentificationException(Throwable cause) {
        super("CUSTOMER_IDENTIFICATION_ALREADY_EXISTS", "A customer with the supplied identification already exists.", cause);
    }
}
