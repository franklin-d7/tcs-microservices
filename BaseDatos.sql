-- BaseDatos.sql
--
-- Reproducible reference for the Flyway migrations in this repository.
-- Flyway migration files remain the single source of truth for application schema changes.
--
-- Instructions:
-- 1. Provision the two databases separately (customer_service and account_service).
-- 2. Connect to customer_service and execute only the CUSTOMER SERVICE section below.
-- 3. Connect to account_service and execute only the ACCOUNT SERVICE section below.
-- 4. Do not execute both sections against one database.
-- 5. For normal application startup, let Flyway apply the migrations. Do not combine
--    manual execution of this reference with Flyway on the same database unless the
--    Flyway history is established through Flyway's supported baseline process.

-- =============================================================================
-- CUSTOMER SERVICE DATABASE: customer_service
-- Sources, in execution order:
--   customer-service/src/main/resources/db/migration/V1__create_customer_schema.sql
--   customer-service/src/main/resources/db/migration/V2__add_customer_version_and_outbox.sql
-- =============================================================================

-- V1__create_customer_schema.sql
CREATE TABLE person (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    gender VARCHAR(20) NOT NULL,
    age INTEGER NOT NULL,
    identification VARCHAR(64) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    CONSTRAINT uk_person_identification UNIQUE (identification),
    CONSTRAINT ck_person_age CHECK (age BETWEEN 0 AND 150),
    CONSTRAINT ck_person_gender CHECK (gender IN ('FEMALE', 'MALE', 'OTHER', 'UNSPECIFIED'))
);

CREATE TABLE customer (
    id UUID PRIMARY KEY,
    customer_identifier UUID NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_customer_person FOREIGN KEY (id) REFERENCES person (id),
    CONSTRAINT uk_customer_identifier UNIQUE (customer_identifier),
    CONSTRAINT ck_customer_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- V2__add_customer_version_and_outbox.sql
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

-- =============================================================================
-- ACCOUNT SERVICE DATABASE: account_service
-- Sources, in execution order:
--   account-service/src/main/resources/db/migration/V1__create_account_schema.sql
--   account-service/src/main/resources/db/migration/V2__add_customer_projection_and_inbox.sql
-- =============================================================================

-- V1__create_account_schema.sql
CREATE TABLE account (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    account_number VARCHAR(64) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    initial_balance NUMERIC(19, 2) NOT NULL,
    current_balance NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_account_number UNIQUE (account_number),
    CONSTRAINT ck_account_type CHECK (account_type IN ('SAVINGS', 'CHECKING', 'CURRENT')),
    CONSTRAINT ck_account_initial_balance_non_negative CHECK (initial_balance >= 0),
    CONSTRAINT ck_account_current_balance_non_negative CHECK (current_balance >= 0),
    CONSTRAINT ck_account_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX ix_account_customer_id ON account (customer_id);

CREATE TABLE movement (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    movement_type VARCHAR(10) NOT NULL,
    movement_kind VARCHAR(20) NOT NULL,
    value NUMERIC(19, 2) NOT NULL,
    resulting_balance NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    reversal_of_movement_id UUID NULL,
    reversal_movement_id UUID NULL,
    CONSTRAINT fk_movement_account FOREIGN KEY (account_id) REFERENCES account (id),
    CONSTRAINT fk_movement_reversal_of FOREIGN KEY (reversal_of_movement_id) REFERENCES movement (id),
    CONSTRAINT fk_movement_reversal FOREIGN KEY (reversal_movement_id) REFERENCES movement (id),
    CONSTRAINT uk_movement_reversal_of UNIQUE (reversal_of_movement_id),
    CONSTRAINT uk_movement_reversal UNIQUE (reversal_movement_id),
    CONSTRAINT ck_movement_type CHECK (movement_type IN ('CREDIT', 'DEBIT')),
    CONSTRAINT ck_movement_kind CHECK (movement_kind IN ('OPENING', 'TRANSACTION', 'REVERSAL')),
    CONSTRAINT ck_movement_value_non_zero CHECK (value <> 0),
    CONSTRAINT ck_movement_resulting_balance_non_negative CHECK (resulting_balance >= 0),
    CONSTRAINT ck_movement_status CHECK (status IN ('BOOKED', 'REVERSED'))
);

CREATE INDEX ix_movement_account_occurred_at ON movement (account_id, occurred_at, id);

-- V2__add_customer_projection_and_inbox.sql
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
