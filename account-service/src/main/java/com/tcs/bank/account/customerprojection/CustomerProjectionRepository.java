package com.tcs.bank.account.customerprojection;

import com.tcs.bank.customer.events.CustomerChangedEvent;

import java.util.Optional;
import java.util.UUID;

public interface CustomerProjectionRepository {

    Optional<CustomerProjection> findByCustomerId(UUID customerId);

    boolean apply(CustomerChangedEvent event);
}
