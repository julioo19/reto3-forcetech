INSERT INTO products (sku, name, price, stock) VALUES
    ('LAP-001', 'Laptop Lenovo ThinkPad', 3500.00, 10),
    ('MOU-001', 'Mouse Logitech M185',      45.00, 50),
    ('KEY-001', 'Teclado Redragon Kumara', 180.00,  5),
    ('MON-001', 'Monitor LG 24"',          650.00,  0)
ON CONFLICT (sku) DO NOTHING;