CREATE TABLE routes (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    origin_city       VARCHAR(100) NOT NULL,
    destination_city  VARCHAR(100) NOT NULL,
    distance_km       INTEGER,
    estimated_duration_hours DECIMAL(4,1),
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                      CHECK (status IN ('ACTIVE','INACTIVE')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_route_cities UNIQUE (origin_city, destination_city)
);

-- Seed major Nigerian routes
INSERT INTO routes (origin_city, destination_city, distance_km, estimated_duration_hours) VALUES
    ('Lagos', 'Abuja', 755, 9.0),
    ('Lagos', 'Port Harcourt', 665, 8.5),
    ('Lagos', 'Ibadan', 120, 2.0),
    ('Lagos', 'Benin City', 303, 4.5),
    ('Abuja', 'Kaduna', 186, 2.5),
    ('Abuja', 'Kano', 375, 5.0),
    ('Abuja', 'Jos', 283, 4.0),
    ('Port Harcourt', 'Enugu', 260, 3.5);

CREATE TABLE schedules (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    route_id        UUID        NOT NULL REFERENCES routes(id),
    operator_id     UUID        NOT NULL REFERENCES operators(id),
    bus_id          UUID        NOT NULL REFERENCES buses(id),
    departure_time  TIMESTAMPTZ NOT NULL,
    arrival_time    TIMESTAMPTZ NOT NULL,
    base_price      BIGINT      NOT NULL,             -- Stored in KOBO (₦ × 100)
    bus_type        VARCHAR(30) NOT NULL,
    available_seats INTEGER     NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED'
                    CHECK (status IN ('SCHEDULED','BOARDING','DEPARTED','COMPLETED','CANCELLED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
