CREATE TABLE wallets (
    id           UUID    PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID    UNIQUE NOT NULL REFERENCES users(id),
    balance      BIGINT  NOT NULL DEFAULT 0,           -- Kobo; never negative
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_balance_non_negative CHECK (balance >= 0)
);

CREATE TABLE wallet_transactions (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id   UUID        NOT NULL REFERENCES wallets(id),
    user_id     UUID        NOT NULL REFERENCES users(id),
    amount      BIGINT      NOT NULL,
    type        VARCHAR(20) NOT NULL
                CHECK (type IN ('CREDIT','DEBIT','REFUND','BONUS')),
    reference   VARCHAR(255) UNIQUE NOT NULL,
    description TEXT,
    balance_before BIGINT NOT NULL,
    balance_after  BIGINT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
