CREATE TABLE stock_movements (
    id UUID PRIMARY KEY,
    stock_id UUID NOT NULL,
    type VARCHAR(20) NOT NULL,
    quantity NUMERIC(14, 3) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_stock_movements_stock
        FOREIGN KEY (stock_id) REFERENCES stocks(id),

    CONSTRAINT fk_stock_movements_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),

    CONSTRAINT ck_stock_movements_type
        CHECK (type IN ('ENTRY', 'EXIT', 'ADJUSTMENT')),

    CONSTRAINT ck_stock_movements_quantity
        CHECK (
            (type = 'ENTRY' AND quantity > 0)
            OR (type = 'EXIT' AND quantity < 0)
            OR (type = 'ADJUSTMENT' AND quantity <> 0)
        ),

    CONSTRAINT ck_stock_movements_reason_not_blank
        CHECK (BTRIM(reason) <> '')
);

CREATE INDEX idx_stock_movements_stock_created_at
    ON stock_movements (stock_id, created_at, id);

CREATE INDEX idx_stock_movements_created_by
    ON stock_movements (created_by);
