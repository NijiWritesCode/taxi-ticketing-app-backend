CREATE TABLE tickets (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id     UUID        UNIQUE NOT NULL REFERENCES bookings(id),
    ticket_ref     VARCHAR(20) UNIQUE NOT NULL,
    qr_token       TEXT        UNIQUE NOT NULL,        -- Signed JWT inside QR
    qr_image_url   TEXT        NOT NULL,
    pdf_url        TEXT,
    status         VARCHAR(20) NOT NULL DEFAULT 'VALID',
    used           BOOLEAN     NOT NULL DEFAULT false,
    used_at        TIMESTAMPTZ,
    scanned_by     UUID REFERENCES users(id),
    issued_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
