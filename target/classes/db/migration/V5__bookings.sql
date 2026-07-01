CREATE TABLE bookings (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID        NOT NULL REFERENCES users(id),
    schedule_id      UUID        NOT NULL REFERENCES schedules(id),
    pnr              VARCHAR(10) UNIQUE NOT NULL,
    status           VARCHAR(30) NOT NULL DEFAULT 'PENDING'
                     CHECK (status IN (
                         'PENDING','PAYMENT_PENDING','CONFIRMED',
                         'CANCELLED','EXPIRED','REFUNDED')),
    total_amount     BIGINT      NOT NULL,            -- Kobo
    idempotency_key  VARCHAR(255) UNIQUE,
    cancellation_reason TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at       TIMESTAMPTZ NOT NULL DEFAULT (now() + INTERVAL '15 minutes')
);

CREATE TABLE booking_seats (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id  UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    seat_id     UUID NOT NULL REFERENCES seats(id),
    seat_number VARCHAR(10) NOT NULL,
    price       BIGINT NOT NULL,
    CONSTRAINT uk_booking_seat UNIQUE (booking_id, seat_id)
);

CREATE TABLE passengers (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id  UUID        NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    first_name  VARCHAR(100) NOT NULL,
    last_name   VARCHAR(100) NOT NULL,
    phone       VARCHAR(20),
    seat_id     UUID REFERENCES seats(id)
);

CREATE TABLE processed_webhooks (
    event_id     VARCHAR(255) PRIMARY KEY,
    provider     VARCHAR(50) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
