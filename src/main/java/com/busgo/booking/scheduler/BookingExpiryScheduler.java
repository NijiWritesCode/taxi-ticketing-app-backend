package com.busgo.booking.scheduler;

import com.busgo.booking.domain.Booking;
import com.busgo.booking.repository.BookingRepository;
import com.busgo.booking.repository.BookingSeatRepository;
import com.busgo.seat.service.SeatLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingExpiryScheduler {

    private final BookingRepository bookingRepo;
    private final SeatLockService   seatLockSvc;
    private final BookingSeatRepository bsRepo;

    /**
     * Expires bookings where payment was never completed within the TTL window.
     * Runs every 2 minutes. Two-layer strategy matches hold expiry pattern.
     */
    @Scheduled(fixedDelay = 120_000)
    @Transactional
    public void expireStaleBookings() {
        List<Booking> stale = bookingRepo.findExpiredActiveBookings(Instant.now());
        if (stale.isEmpty()) return;

        log.info("Expiring {} stale bookings", stale.size());
        stale.forEach(booking -> {
            booking.expire();
            bookingRepo.save(booking);
            // Release seat locks so other passengers can book
            List<String> seatNumbers = bsRepo.findSeatNumbersByBookingId(booking.getId());
            seatLockSvc.releaseSeats(booking.getScheduleId(), seatNumbers);
            log.debug("Expired booking {} and released {} seats", booking.getPnr(), seatNumbers.size());
        });
    }
}
