-- ЗАЩИТА 1.2. CREATE TABLE задаёт структуру таблицы (DDL).
-- IF NOT EXISTS пропускает создание, если таблица уже есть.
CREATE TABLE IF NOT EXISTS tickets (
    -- PRIMARY KEY однозначно определяет билет. Повторы и NULL запрещены.
    email VARCHAR(254) PRIMARY KEY,
    -- NOT NULL требует значение. Уникальность телефона здесь не проверяется.
    phone VARCHAR(12) NOT NULL,
    owner_name VARCHAR NOT NULL,
    route_name VARCHAR NOT NULL,
    ticket_class VARCHAR NOT NULL,
    -- CHECK не даст записать нулевую или отрицательную цену.
    base_price DOUBLE PRECISION NOT NULL CHECK (base_price > 0),
    balance DECIMAL(18,2) NOT NULL CHECK (balance >= 0),
    ticket_type VARCHAR NOT NULL CHECK (ticket_type IN ('PASSENGER','VEHICLE')),
    vehicle_type VARCHAR,
    vehicle_cost DOUBLE PRECISION,
    vehicle_count INT
);
-- Один билет может иметь много услуг. Имя и цену билета храним один раз в tickets.
CREATE TABLE IF NOT EXISTS ticket_options (
    -- AUTO_INCREMENT выдаёт каждой записи услуги свой номер.
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    -- REFERENCES задаёт внешний ключ. Почта может повторяться, но билет должен существовать.
    ticket_email VARCHAR(254) NOT NULL REFERENCES tickets(email),
    option_name VARCHAR NOT NULL,
    option_price DOUBLE PRECISION NOT NULL CHECK (option_price >= 0)
);
-- Несколько промокодов относятся к одному билету. Их можно добавлять независимо от услуг.
CREATE TABLE IF NOT EXISTS ticket_promos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_email VARCHAR(254) NOT NULL REFERENCES tickets(email),
    promo_code VARCHAR NOT NULL,
    promo_discount DOUBLE PRECISION NOT NULL,
    expiration_date DATE NOT NULL
);

-- Сохраняем билеты из части 1 при обновлении схемы.
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS paid BOOLEAN DEFAULT FALSE NOT NULL;
