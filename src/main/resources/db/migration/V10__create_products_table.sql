CREATE TABLE products (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    sku VARCHAR(50) NOT NULL,
    barcode VARCHAR(50),
    description VARCHAR(1000),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_products_name_not_blank
        CHECK (BTRIM(name) <> ''),

    CONSTRAINT ck_products_sku_not_blank
        CHECK (BTRIM(sku) <> ''),

    CONSTRAINT ck_products_barcode_not_blank
        CHECK (barcode IS NULL OR BTRIM(barcode) <> '')
);

CREATE UNIQUE INDEX uk_products_sku
    ON products (UPPER(sku));

CREATE UNIQUE INDEX uk_products_barcode
    ON products (barcode);