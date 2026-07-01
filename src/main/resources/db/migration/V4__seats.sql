CREATE TABLE seats (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    schedule_id   UUID        NOT NULL REFERENCES schedules(id) ON DELETE CASCADE,
    seat_number   VARCHAR(10) NOT NULL,
    seat_type     VARCHAR(20) NOT NULL DEFAULT 'REGULAR'
                  CHECK (seat_type IN ('REGULAR','WINDOW','AISLE')),
    status        VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
                  CHECK (status IN ('AVAILABLE','LOCKED','BOOKED')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- THE MOST IMPORTANT CONSTRAINT IN THE ENTIRE SYSTEM
    CONSTRAINT uk_schedule_seat UNIQUE (schedule_id, seat_number)
);
