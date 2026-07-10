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
VALUES (
    'admin',
    'admin@soap.dev',
    'ADMIN',
    '$2y$10$fhVXsnPgotCES7ZSurXtWeDAIpXzGb2.muqkjehY1sd1oGC2avWmi',
    true
);