CREATE TABLE customer_projection (
    customer_id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    identification VARCHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL,
    aggregate_version BIGINT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_customer_projection_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_customer_projection_aggregate_version CHECK (aggregate_version >= 0)
);

CREATE TABLE customer_event_inbox (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
);
