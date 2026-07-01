CREATE TABLE payments (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id        UUID        NOT NULL REFERENCES bookings(id),
    reference         VARCHAR(255) UNIQUE NOT NULL,   -- Paystack reference
    idempotency_key   VARCHAR(255) UNIQUE NOT NULL,
    provider          VARCHAR(20) NOT NULL DEFAULT 'PAYSTACK',
    amount            BIGINT      NOT NULL,            -- Kobo
    currency          VARCHAR(5)  NOT NULL DEFAULT 'NGN',
    channel           VARCHAR(30),                     -- card, bank_transfer, ussd
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                      CHECK (status IN ('PENDING','SUCCESS','FAILED','REFUNDED')),
    provider_response JSONB,
    paid_at           TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
