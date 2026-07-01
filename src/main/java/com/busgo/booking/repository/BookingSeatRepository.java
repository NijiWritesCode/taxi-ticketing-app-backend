package com.busgo.booking.repository;

import com.busgo.booking.domain.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BookingSeatRepository extends JpaRepository<BookingSeat, UUID> {
    List<BookingSeat> findByBookingId(UUID bookingId);

    @org.springframework.data.jpa.repository.Query("SELECT bs.seatNumber FROM BookingSeat bs WHERE bs.booking.id = :bookingId")
    List<String> findSeatNumbersByBookingId(UUID bookingId);
}
