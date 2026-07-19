package com.tcs.bank.customer.messaging.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_outbox_event")
public class CustomerOutboxEventEntity {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "aggregate_version", nullable = false, updatable = false)
    private long aggregateVersion;

    @Column(name = "schema_version", nullable = false, updatable = false)
    private int schemaVersion;

    @Column(name = "payload", nullable = false, columnDefinition = "text", updatable = false)
    private String payload;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "publish_attempts", nullable = false)
    private int publishAttempts;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    protected CustomerOutboxEventEntity() {
    }

    public CustomerOutboxEventEntity(
            UUID eventId,
            UUID customerId,
            long aggregateVersion,
            int schemaVersion,
            String payload,
            Instant occurredAt
    ) {
        this.eventId = eventId;
        this.customerId = customerId;
        this.aggregateVersion = aggregateVersion;
        this.schemaVersion = schemaVersion;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public long getAggregateVersion() {
        return aggregateVersion;
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public int getPublishAttempts() {
        return publishAttempts;
    }

    public void markPublished(Instant publishedAt) {
        this.publishedAt = publishedAt;
        this.publishAttempts++;
        this.lastError = null;
    }

    public void markFailed(String error) {
        this.publishAttempts++;
        this.lastError = error == null ? "Unknown publication failure." : error.substring(0, Math.min(error.length(), 1000));
    }
}
