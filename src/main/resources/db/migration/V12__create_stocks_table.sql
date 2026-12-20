CREATE TABLE stocks (
    id UUID PRIMARY KEY,
    unit_product_id UUID NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_stocks_unit_product
        FOREIGN KEY (unit_product_id) REFERENCES unit_products(id),

    CONSTRAINT uk_stocks_unit_product
        UNIQUE (unit_product_id),

    CONSTRAINT ck_stocks_quantity_non_negative
        CHECK (quantity >= 0)
);

-- Initialize stock for assignments created before stock management was introduced.
INSERT INTO stocks (id, unit_product_id)
SELECT gen_random_uuid(), id FROM unit_products;
