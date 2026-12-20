ALTER TABLE sales
    DROP CONSTRAINT ck_sales_status,
    DROP CONSTRAINT ck_sales_cancellation;

ALTER TABLE sales
    ADD CONSTRAINT ck_sales_status
        CHECK (status IN ('PENDING', 'COMPLETED', 'REFUNDED', 'CANCELED')),
    ADD CONSTRAINT ck_sales_cancellation
        CHECK (
            (status <> 'CANCELED'
                AND canceled_by IS NULL
                AND canceled_at IS NULL
                AND cancellation_reason IS NULL)
            OR (status = 'CANCELED'
                AND canceled_by IS NOT NULL
                AND canceled_at IS NOT NULL
                AND canceled_at >= created_at
                AND cancellation_reason IS NOT NULL
                AND BTRIM(cancellation_reason) <> '')
        );
