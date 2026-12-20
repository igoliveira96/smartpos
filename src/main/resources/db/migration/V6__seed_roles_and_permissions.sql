INSERT INTO roles (id, name, description)
VALUES
    (
        gen_random_uuid(),
        'ADMIN',
        'System administrator'
    ),
    (
        gen_random_uuid(),
        'MANAGER',
        'Store manager'
    ),
    (
        gen_random_uuid(),
        'OPERATOR',
        'SmartPOS operator'
    );

INSERT INTO permissions (id, name, description)
VALUES
    -- Users
    (gen_random_uuid(), 'USER_CREATE', 'Create users'),
    (gen_random_uuid(), 'USER_READ', 'View users'),
    (gen_random_uuid(), 'USER_UPDATE', 'Update users'),
    (gen_random_uuid(), 'USER_ASSIGN_ROLE', 'Assign roles to users'),

    -- Products
    (gen_random_uuid(), 'PRODUCT_CREATE', 'Create products'),
    (gen_random_uuid(), 'PRODUCT_READ', 'View products'),
    (gen_random_uuid(), 'PRODUCT_UPDATE', 'Update products'),

    -- Orders
    (gen_random_uuid(), 'ORDER_CREATE', 'Create orders'),
    (gen_random_uuid(), 'ORDER_READ', 'View orders'),
    (gen_random_uuid(), 'ORDER_CANCEL', 'Cancel orders'),

    -- Payments
    (gen_random_uuid(), 'PAYMENT_CREATE', 'Process payments'),
    (gen_random_uuid(), 'PAYMENT_REFUND', 'Refund payments'),

    -- Reports
    (gen_random_uuid(), 'REPORT_READ', 'View reports');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'MANAGER'
AND p.name IN (
    'PRODUCT_CREATE',
    'PRODUCT_READ',
    'PRODUCT_UPDATE',
    'ORDER_CREATE',
    'ORDER_READ',
    'ORDER_CANCEL',
    'PAYMENT_CREATE',
    'PAYMENT_REFUND',
    'REPORT_READ'
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'OPERATOR'
AND p.name IN (
    'PRODUCT_READ',
    'ORDER_CREATE',
    'ORDER_READ',
    'PAYMENT_CREATE'
);

