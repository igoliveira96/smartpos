CREATE TABLE sale_payments (
    id UUID PRIMARY KEY,
    sale_id UUID NOT NULL,
    payment_method_id UUID NOT NULL,
    amount NUMERIC(14, 2) NOT NULL,
    received_amount NUMERIC(14, 2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_sale_payments_sale
        FOREIGN KEY (sale_id) REFERENCES sales(id),

    CONSTRAINT fk_sale_payments_payment_method
        FOREIGN KEY (payment_method_id) REFERENCES payment_methods(id),

    CONSTRAINT ck_sale_payments_amount_positive
        CHECK (amount > 0),

    CONSTRAINT ck_sale_payments_received_amount
        CHECK (received_amount IS NULL OR received_amount >= amount)
);

CREATE INDEX idx_sale_payments_sale_id
    ON sale_payments (sale_id);

CREATE INDEX idx_sale_payments_payment_method_id
    ON sale_payments (payment_method_id);
