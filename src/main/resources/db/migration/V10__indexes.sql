-- User lookups
CREATE INDEX idx_users_email   ON users(email)  WHERE status = 'ACTIVE';
CREATE INDEX idx_users_phone   ON users(phone)  WHERE status = 'ACTIVE';
CREATE INDEX idx_users_provider ON users(provider, provider_id);

-- Route search (most common read path)
CREATE INDEX idx_routes_cities ON routes(origin_city, destination_city)
    WHERE status = 'ACTIVE';

-- Schedule search
CREATE INDEX idx_schedules_route_dep ON schedules(route_id, departure_time, status)
    WHERE status = 'SCHEDULED';

-- Seat availability
CREATE INDEX idx_seats_schedule_status ON seats(schedule_id, status);

-- Booking lookups
CREATE INDEX idx_bookings_user    ON bookings(user_id, created_at DESC);
CREATE INDEX idx_bookings_pnr     ON bookings(pnr);
CREATE INDEX idx_bookings_expires ON bookings(expires_at)
    WHERE status IN ('PENDING','PAYMENT_PENDING');

-- Payment lookups
CREATE INDEX idx_payments_reference  ON payments(reference);
CREATE INDEX idx_payments_booking_id ON payments(booking_id);

-- Audit log queries
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id, created_at DESC);

-- Wallet
CREATE INDEX idx_wallet_transactions_wallet ON wallet_transactions(wallet_id, created_at DESC);
