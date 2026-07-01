package com.busgo.booking.repository;

import com.busgo.booking.domain.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByPnr(String pnr);
    Optional<Booking> findByIdempotencyKey(String key);
    List<Booking> findByUserIdOrderByCreatedAtDesc(UUID userId);
    org.springframework.data.domain.Page<Booking> findByStatus(com.busgo.booking.domain.BookingStatus status, org.springframework.data.domain.Pageable pageable);
    List<Booking> findByScheduleId(UUID scheduleId);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.status IN ('PENDING','PAYMENT_PENDING')
          AND b.expiresAt < :now
        """)
    List<Booking> findExpiredActiveBookings(@Param("now") Instant now);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.scheduleId = :scheduleId
          AND b.status = 'CONFIRMED'
        """)
    List<Booking> findConfirmedBySchedule(@Param("scheduleId") UUID scheduleId);
}
