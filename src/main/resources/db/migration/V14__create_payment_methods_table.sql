CREATE TABLE payment_methods (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_payment_methods_code_not_blank
        CHECK (BTRIM(code) <> ''),

    CONSTRAINT ck_payment_methods_name_not_blank
        CHECK (BTRIM(name) <> '')
);

CREATE UNIQUE INDEX uk_payment_methods_code
    ON payment_methods (UPPER(code));
