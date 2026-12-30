CREATE TABLE IF NOT EXISTS orders (
    id_order     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id  TEXT        NOT NULL,
    status       TEXT        NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT orders_status_valid
        CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'FAILED'))
);

CREATE TABLE IF NOT EXISTS order_items (
    id_order_item  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id       BIGINT  NOT NULL,
    product_id     BIGINT  NOT NULL,
    quantity       INTEGER NOT NULL,

    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id)
        REFERENCES orders (id_order)
        ON DELETE CASCADE,
    CONSTRAINT order_items_quantity_positive
        CHECK (quantity > 0)
);

CREATE TABLE IF NOT EXISTS order_status_history (
    id_history   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id     BIGINT      NOT NULL,
    from_status  TEXT,
    to_status    TEXT        NOT NULL,
    reason       TEXT,
    trace_id     TEXT,
    changed_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_history_order
        FOREIGN KEY (order_id)
        REFERENCES orders (id_order)
        ON DELETE CASCADE,
    CONSTRAINT history_to_status_valid
        CHECK (to_status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'FAILED')),
    CONSTRAINT history_from_status_valid
        CHECK (from_status IS NULL OR from_status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items (order_id);
CREATE INDEX IF NOT EXISTS idx_history_order_id     ON order_status_history (order_id, changed_at);