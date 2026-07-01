CREATE TABLE operators (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name         VARCHAR(255) NOT NULL,
    logo_url     TEXT,
    contact_email VARCHAR(255),
    contact_phone VARCHAR(20),
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                 CHECK (status IN ('ACTIVE','SUSPENDED')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE buses (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    operator_id UUID        NOT NULL REFERENCES operators(id),
    plate_number VARCHAR(20) UNIQUE NOT NULL,
    bus_type    VARCHAR(30) NOT NULL
                CHECK (bus_type IN ('STANDARD','EXECUTIVE','LUXURY','MINI')),
    total_seats INTEGER     NOT NULL,
    amenities   JSONB,                               -- {"ac":true,"usb":true,"wifi":false}
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                CHECK (status IN ('ACTIVE','MAINTENANCE','RETIRED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
