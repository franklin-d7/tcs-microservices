package com.tcs.bank.account.domain.exception;

import java.util.UUID;

public final class CustomerInactiveException extends DomainException {

    public CustomerInactiveException(UUID customerId) {
        super("CUSTOMER_INACTIVE", "Customer %s is inactive and cannot own a new account.".formatted(customerId));
    }
}
