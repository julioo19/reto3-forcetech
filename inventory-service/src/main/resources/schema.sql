CREATE TABLE IF NOT EXISTS products (
    id_product         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku         TEXT           NOT NULL UNIQUE,
    name        TEXT           NOT NULL,
    price       DECIMAL(19, 2) NOT NULL,
    stock       INTEGER        NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT products_sku_not_blank   CHECK (btrim(sku) <> '' AND char_length(sku) <= 50),
    CONSTRAINT products_name_not_blank  CHECK (btrim(name) <> '' AND char_length(name) <= 150),
    CONSTRAINT products_price_non_negative  CHECK (price >= 0),
    CONSTRAINT products_stock_non_negative  CHECK (stock >= 0)
);
