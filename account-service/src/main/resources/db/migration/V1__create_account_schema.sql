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
