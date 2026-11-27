-- Reference schema for Smart Expense Tracker (PostgreSQL).
-- The backend creates/updates these tables automatically (spring.jpa.hibernate.ddl-auto=update),
-- so running this file is optional. It is here to document the data model.

CREATE TABLE IF NOT EXISTS users (
    id                   BIGSERIAL PRIMARY KEY,
    name                 VARCHAR(100)  NOT NULL,
    email                VARCHAR(150)  NOT NULL UNIQUE,
    password_hash        VARCHAR(255)  NOT NULL,
    monthly_savings_goal NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at           TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS categories (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(100)     NOT NULL,
    type          VARCHAR(10)      NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    discretionary BOOLEAN          NOT NULL DEFAULT FALSE,
    elasticity    DOUBLE PRECISION NOT NULL DEFAULT 0 CHECK (elasticity BETWEEN 0 AND 1),
    user_id       BIGINT           NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE (user_id, name, type)
);

CREATE TABLE IF NOT EXISTS transactions (
    id          BIGSERIAL PRIMARY KEY,
    amount      NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    type        VARCHAR(10)   NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    description VARCHAR(255),
    txn_date    DATE          NOT NULL,
    category_id BIGINT        NOT NULL REFERENCES categories(id),
    user_id     BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at  TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_tx_user_date ON transactions (user_id, txn_date);

-- Example: monthly summary
-- SELECT type, SUM(amount) FROM transactions
--  WHERE user_id = 1 AND txn_date BETWEEN '2026-11-01' AND '2026-11-30' GROUP BY type;
--
-- Example: category-wise report
-- SELECT c.name, SUM(t.amount) AS total
--   FROM transactions t JOIN categories c ON c.id = t.category_id
--  WHERE t.user_id = 1 AND t.type = 'EXPENSE' AND t.txn_date BETWEEN '2026-11-01' AND '2026-11-30'
--  GROUP BY c.name ORDER BY total DESC;
