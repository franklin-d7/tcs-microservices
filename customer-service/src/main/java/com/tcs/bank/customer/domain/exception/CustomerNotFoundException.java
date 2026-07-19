package com.tcs.bank.customer.domain.exception;

import java.util.UUID;

public final class CustomerNotFoundException extends DomainException {

    public CustomerNotFoundException(UUID customerId) {
        super("CUSTOMER_NOT_FOUND", "Customer %s was not found.".formatted(customerId));
    }
}
