package com.tcs.bank.account.messaging;

import com.tcs.bank.account.customerprojection.CustomerProjectionRepository;
import com.tcs.bank.account.messaging.inbox.CustomerEventInbox;
import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerChangedEventHandler {

    private final CustomerEventInbox customerEventInbox;
    private final CustomerProjectionRepository customerProjectionRepository;

    public CustomerChangedEventHandler(
            CustomerEventInbox customerEventInbox,
            CustomerProjectionRepository customerProjectionRepository
    ) {
        this.customerEventInbox = customerEventInbox;
        this.customerProjectionRepository = customerProjectionRepository;
    }

    /**
     * The inbox insert and version-aware projection update share one database transaction. A
     * failed projection update rolls back the inbox entry so the broker can retry the event.
     */
    @Transactional
    public void handle(CustomerChangedEvent event) {
        if (event.schemaVersion() != CustomerChangedEvent.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported customer event schema version: " + event.schemaVersion());
        }
        if (!customerEventInbox.register(event.eventId())) {
            return;
        }
        if (customerProjectionRepository.apply(event)) {
            return;
        }
    }
}
