CREATE TABLE sale_items (
    id UUID PRIMARY KEY,
    sale_id UUID NOT NULL,
    unit_product_id UUID NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    product_sku VARCHAR(50) NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    discount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total NUMERIC(14, 2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_sale_items_sale
        FOREIGN KEY (sale_id) REFERENCES sales(id),

    CONSTRAINT fk_sale_items_unit_product
        FOREIGN KEY (unit_product_id) REFERENCES unit_products(id),

    CONSTRAINT ck_sale_items_product_name_not_blank
        CHECK (BTRIM(product_name) <> ''),

    CONSTRAINT ck_sale_items_product_sku_not_blank
        CHECK (BTRIM(product_sku) <> ''),

    CONSTRAINT ck_sale_items_quantity_positive
        CHECK (quantity > 0),

    CONSTRAINT ck_sale_items_amounts
        CHECK (
            unit_price >= 0
            AND discount >= 0
            AND total >= 0
            AND total = ROUND(quantity * unit_price, 2) - discount
        )
);

CREATE INDEX idx_sale_items_sale_id
    ON sale_items (sale_id);

CREATE INDEX idx_sale_items_unit_product_id
    ON sale_items (unit_product_id);
