CREATE TABLE IF NOT EXISTS categories (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR NOT NULL,
    description VARCHAR(500)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_category_name_lower ON categories (LOWER(name));

CREATE TABLE IF NOT EXISTS products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR NOT NULL,
    description VARCHAR(2000),
    price NUMERIC(12,2) NOT NULL CHECK ( price >= 0.01 ),
    category_id BIGINT,
    image_url TEXT,
    active BOOLEAN NOT NULL DEFAULT true,

    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT
);