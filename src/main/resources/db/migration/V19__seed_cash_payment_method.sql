INSERT INTO payment_methods (id, code, name, active)
VALUES (
    gen_random_uuid(),
    'CASH',
    'Dinheiro',
    TRUE
)
ON CONFLICT ((UPPER(code)))
DO UPDATE SET
    code = EXCLUDED.code,
    name = EXCLUDED.name,
    active = EXCLUDED.active,
    updated_at = NOW();