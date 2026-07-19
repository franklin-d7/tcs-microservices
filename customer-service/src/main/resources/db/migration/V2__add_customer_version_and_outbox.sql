ALTER TABLE person
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE customer_outbox_event (
    event_id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    aggregate_version BIGINT NOT NULL,
    schema_version INTEGER NOT NULL,
    payload TEXT NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE NULL,
    publish_attempts INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(1000) NULL,
    CONSTRAINT ck_customer_outbox_aggregate_version CHECK (aggregate_version >= 0),
    CONSTRAINT ck_customer_outbox_schema_version CHECK (schema_version >= 1),
    CONSTRAINT ck_customer_outbox_publish_attempts CHECK (publish_attempts >= 0)
);

CREATE INDEX ix_customer_outbox_unpublished
    ON customer_outbox_event (occurred_at, event_id)
    WHERE published_at IS NULL;
