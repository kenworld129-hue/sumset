-- 001_initial_schema.sql: R1 の初期スキーマ（6 テーブル）
-- 設計の理由は docs/db_redesign_notes.md。適用は
--   psql -v ON_ERROR_STOP=1 -1 -f db/migrations/001_initial_schema.sql
-- 一度適用したこのファイルは書き換えず、変更は次の番号のファイルで行う

-- 利用者。主キーは DB が採番する
CREATE TABLE users (
    user_id       BIGINT GENERATED ALWAYS AS IDENTITY,
    username      VARCHAR(50) NOT NULL,
    password_hash TEXT NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_users PRIMARY KEY (user_id),
    CONSTRAINT uq_users_username UNIQUE (username)
);

-- カテゴリ。主キーは利用者が決めるコード（採番なし）
CREATE TABLE categories (
    category_id   BIGINT NOT NULL,
    category_name VARCHAR(50) NOT NULL,
    is_income     BOOLEAN NOT NULL DEFAULT false,
    is_deleted    BOOLEAN NOT NULL DEFAULT false,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_categories PRIMARY KEY (category_id)
);

-- 口座（お金の置き場）。主キーは利用者が決めるコード
CREATE TABLE accounts (
    account_id   BIGINT NOT NULL,
    account_name VARCHAR(50) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    is_deleted   BOOLEAN NOT NULL DEFAULT false,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_accounts PRIMARY KEY (account_id),
    CONSTRAINT ck_accounts_account_type CHECK (account_type IN ('CASH', 'BANK'))
);

-- 支払手段。主キーは利用者が決めるコード。決済条件 3 列は全て NULL（即時決済）か全て値あり
CREATE TABLE payment_methods (
    payment_method_id       BIGINT NOT NULL,
    method_name             VARCHAR(50) NOT NULL,
    account_id              BIGINT NOT NULL,
    closing_day             INTEGER,
    settlement_day          INTEGER,
    settlement_month_offset INTEGER,
    is_deleted              BOOLEAN NOT NULL DEFAULT false,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_payment_methods PRIMARY KEY (payment_method_id),
    CONSTRAINT fk_payment_methods_account FOREIGN KEY (account_id) REFERENCES accounts (account_id),
    CONSTRAINT ck_payment_methods_settlement_terms CHECK (
        (closing_day IS NULL AND settlement_day IS NULL AND settlement_month_offset IS NULL)
        OR (closing_day IS NOT NULL AND settlement_day IS NOT NULL AND settlement_month_offset IS NOT NULL
            AND closing_day BETWEEN 1 AND 31
            AND settlement_day BETWEEN 1 AND 31
            AND settlement_month_offset BETWEEN 1 AND 2)
    )
);

CREATE INDEX ix_payment_methods_account_id ON payment_methods (account_id);

-- 取引。金額は常に正、方向はカテゴリが決める。支払手段か入金先のどちらか一方だけを持つ
CREATE TABLE transactions (
    transaction_id     BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id            BIGINT NOT NULL,
    category_id        BIGINT NOT NULL,
    amount             NUMERIC(12, 0) NOT NULL,
    transaction_date   DATE NOT NULL,
    description        TEXT NOT NULL DEFAULT '',
    payment_method_id  BIGINT,
    deposit_account_id BIGINT,
    settlement_date    DATE NOT NULL,
    is_settled         BOOLEAN NOT NULL DEFAULT false,
    is_deleted         BOOLEAN NOT NULL DEFAULT false,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_transactions PRIMARY KEY (transaction_id),
    CONSTRAINT fk_transactions_user FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT fk_transactions_category FOREIGN KEY (category_id) REFERENCES categories (category_id),
    CONSTRAINT fk_transactions_payment_method FOREIGN KEY (payment_method_id) REFERENCES payment_methods (payment_method_id),
    CONSTRAINT fk_transactions_deposit_account FOREIGN KEY (deposit_account_id) REFERENCES accounts (account_id),
    CONSTRAINT ck_transactions_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_transactions_settlement_date CHECK (settlement_date >= transaction_date),
    CONSTRAINT ck_transactions_method_or_deposit CHECK ((payment_method_id IS NULL) <> (deposit_account_id IS NULL))
);

CREATE INDEX ix_transactions_transaction_date   ON transactions (transaction_date);
CREATE INDEX ix_transactions_settlement_date    ON transactions (settlement_date);
CREATE INDEX ix_transactions_user_id            ON transactions (user_id);
CREATE INDEX ix_transactions_category_id        ON transactions (category_id);
CREATE INDEX ix_transactions_payment_method_id  ON transactions (payment_method_id);
CREATE INDEX ix_transactions_deposit_account_id ON transactions (deposit_account_id);

-- 予算。カテゴリ×月で 1 件。取り消しは金額 0（論理削除なし）
CREATE TABLE budgets (
    budget_id    BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id      BIGINT NOT NULL,
    category_id  BIGINT NOT NULL,
    budget_month DATE NOT NULL,
    amount       NUMERIC(12, 0) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_budgets PRIMARY KEY (budget_id),
    CONSTRAINT fk_budgets_user FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT fk_budgets_category FOREIGN KEY (category_id) REFERENCES categories (category_id),
    CONSTRAINT uq_budgets_category_month UNIQUE (category_id, budget_month),
    CONSTRAINT ck_budgets_budget_month_first_day CHECK (budget_month = date_trunc('month', budget_month)::date),
    CONSTRAINT ck_budgets_amount_non_negative CHECK (amount >= 0)
);

CREATE INDEX ix_budgets_user_id ON budgets (user_id);
