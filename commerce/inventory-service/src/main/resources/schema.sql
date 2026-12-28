CREATE TABLE IF NOT EXISTS inventory (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 0),
    reserved_quantity INTEGER NOT NULL DEFAULT 0 CHECK (reserved_quantity >= 0),
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT uq_inventory_product_id UNIQUE (product_id),
    CONSTRAINT check_reserved_quantity_less_quantity CHECK (reserved_quantity <= quantity)
);