package com.tcs.bank.account.customerprojection;

import java.util.UUID;

public record CustomerProjection(
        UUID customerId,
        String name,
        String identification,
        CustomerProjectionStatus status,
        long aggregateVersion
) {

    public boolean isActive() {
        return status == CustomerProjectionStatus.ACTIVE;
    }
}
