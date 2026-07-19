package com.tcs.bank.customer.domain.exception;

public final class InvalidCustomerDataException extends DomainException {

    public InvalidCustomerDataException(String detail) {
        super("INVALID_CUSTOMER_DATA", detail);
    }
}
