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
