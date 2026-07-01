CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE, -- Добавили колонку
    password VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

-- Тестовый Admin с паролем Admin1 и добавленным email
INSERT INTO users (username, email, role, password, enabled)
VALUES ('admin', 'admin@soap.dev', 'ADMIN', '$2a$10$X5ptY7OfUvI9sz7Sn.t8Ge8v8Z9X2p2fghg9e8Mv99vE6Wv7w/u1i', true);