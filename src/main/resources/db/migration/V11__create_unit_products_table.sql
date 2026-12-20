CREATE TABLE unit_products (
    id UUID PRIMARY KEY,
    unit_id UUID NOT NULL,
    product_id UUID NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_unit_products_unit
        FOREIGN KEY (unit_id) REFERENCES units(id),

    CONSTRAINT fk_unit_products_product
        FOREIGN KEY (product_id) REFERENCES products(id),

    CONSTRAINT uk_unit_products_unit_product
        UNIQUE (unit_id, product_id),

    CONSTRAINT ck_unit_products_price_non_negative
        CHECK (price >= 0)
);

CREATE INDEX idx_unit_products_product_id
    ON unit_products (product_id);