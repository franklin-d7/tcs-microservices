package com.tcs.bank.customer.messaging.outbox;

import com.tcs.bank.customer.domain.model.Customer;
import com.tcs.bank.customer.events.CustomerChangedEvent;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Component
public class CustomerOutbox {

    private final CustomerOutboxEventJpaRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public CustomerOutbox(CustomerOutboxEventJpaRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    public void append(Customer customer) {
        var event = new CustomerChangedEvent(
                UUID.randomUUID(),
                CustomerChangedEvent.CURRENT_SCHEMA_VERSION,
                customer.customerIdentifier(),
                customer.name(),
                customer.identification(),
                customer.status().name(),
                requiredAggregateVersion(customer),
                Instant.now()
        );
        outboxEventRepository.save(new CustomerOutboxEventEntity(
                event.eventId(),
                event.customerId(),
                event.aggregateVersion(),
                event.schemaVersion(),
                serialize(event),
                event.occurredAt()
        ));
    }

    private long requiredAggregateVersion(Customer customer) {
        if (customer.version() == null) {
            throw new IllegalStateException("A persisted customer version is required before creating an outbox event.");
        }
        return customer.version();
    }

    private String serialize(CustomerChangedEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Customer event payload could not be serialized.", exception);
        }
    }
}
