package com.tcs.bank.account.messaging.inbox;

import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public class CustomerEventInbox {

    private final CustomerEventInboxJpaRepository customerEventInboxJpaRepository;

    public CustomerEventInbox(CustomerEventInboxJpaRepository customerEventInboxJpaRepository) {
        this.customerEventInboxJpaRepository = customerEventInboxJpaRepository;
    }

    public boolean register(UUID eventId) {
        return customerEventInboxJpaRepository.registerIfAbsent(eventId, Instant.now()) == 1;
    }
}
