CREATE TABLE sales (
    id UUID PRIMARY KEY,
    unit_id UUID NOT NULL,
    created_by UUID NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    subtotal NUMERIC(14, 2) NOT NULL,
    discount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total NUMERIC(14, 2) NOT NULL,
    canceled_by UUID,
    canceled_at TIMESTAMPTZ,
    cancellation_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_sales_unit
        FOREIGN KEY (unit_id) REFERENCES units(id),

    CONSTRAINT fk_sales_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),

    CONSTRAINT fk_sales_canceled_by
        FOREIGN KEY (canceled_by) REFERENCES users(id),

    CONSTRAINT uk_sales_unit_idempotency_key
        UNIQUE (unit_id, idempotency_key),

    CONSTRAINT ck_sales_idempotency_key_not_blank
        CHECK (BTRIM(idempotency_key) <> ''),

    CONSTRAINT ck_sales_status
        CHECK (status IN ('COMPLETED', 'CANCELED')),

    CONSTRAINT ck_sales_amounts
        CHECK (
            subtotal >= 0
            AND discount >= 0
            AND discount <= subtotal
            AND total = subtotal - discount
        ),

    CONSTRAINT ck_sales_cancellation
        CHECK (
            (status = 'COMPLETED'
                AND canceled_by IS NULL
                AND canceled_at IS NULL
                AND cancellation_reason IS NULL)
            OR (status = 'CANCELED'
                AND canceled_by IS NOT NULL
                AND canceled_at IS NOT NULL
                AND canceled_at >= created_at
                AND cancellation_reason IS NOT NULL
                AND BTRIM(cancellation_reason) <> '')
        )
);

CREATE INDEX idx_sales_unit_created_at
    ON sales (unit_id, created_at, id);

CREATE INDEX idx_sales_created_by
    ON sales (created_by);

CREATE INDEX idx_sales_canceled_by
    ON sales (canceled_by);
