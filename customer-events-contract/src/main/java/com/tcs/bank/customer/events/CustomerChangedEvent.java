package com.tcs.bank.customer.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Versioned integration contract emitted when a customer changes.
 *
 * <p>{@code customerId} is the customer-service {@code customerIdentifier}; it is the only
 * customer identifier shared with account-service.</p>
 */
public record CustomerChangedEvent(
        UUID eventId,
        int schemaVersion,
        UUID customerId,
        String name,
        String identification,
        String status,
        long aggregateVersion,
        Instant occurredAt
) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public CustomerChangedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId is required.");
        customerId = Objects.requireNonNull(customerId, "customerId is required.");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt is required.");
        name = requireText("name", name);
        identification = requireText("identification", identification);
        status = requireText("status", status);
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive.");
        }
        if (aggregateVersion < 0) {
            throw new IllegalArgumentException("aggregateVersion must not be negative.");
        }
    }

    private static String requireText(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.trim();
    }
}
