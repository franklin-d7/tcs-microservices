package com.tcs.bank.account.domain.exception;

import java.util.UUID;

public final class CustomerProjectionNotReadyException extends DomainException {

    public CustomerProjectionNotReadyException(UUID customerId) {
        super(
                "CUSTOMER_PROJECTION_NOT_READY",
                "Customer %s has not been synchronized yet. Retry the request shortly.".formatted(customerId)
        );
    }
}
