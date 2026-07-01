package com.busgo.booking.service;

import com.busgo.auth.domain.User;
import com.busgo.auth.repository.UserRepository;
import com.busgo.booking.domain.Booking;
import com.busgo.booking.domain.BookingSeat;
import com.busgo.booking.domain.BookingStatus;
import com.busgo.booking.dto.BookingResponse;
import com.busgo.booking.dto.CreateBookingRequest;
import com.busgo.booking.event.BookingCancelledEvent;
import com.busgo.booking.event.BookingConfirmedEvent;
import com.busgo.booking.repository.BookingRepository;
import com.busgo.booking.repository.BookingSeatRepository;
import com.busgo.common.audit.AuditService;
import com.busgo.common.exception.BookingException;
import com.busgo.common.exception.SeatLockException;
import com.busgo.common.exception.UnauthorizedException;
import com.busgo.common.idempotency.IdempotencyService;
import com.busgo.common.util.CurrencyUtil;
import com.busgo.common.util.PnrGenerator;
import com.busgo.payment.dto.PaystackInitResponse;
import com.busgo.payment.service.PaymentService;
import com.busgo.schedule.repository.ScheduleRepository;
import com.busgo.seat.domain.Seat;
import com.busgo.seat.repository.SeatRepository;
import com.busgo.seat.service.SeatLockService;
import com.busgo.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository      bookingRepo;
    private final BookingSeatRepository  bsRepo;
    private final SeatRepository         seatRepo;
    private final ScheduleRepository     scheduleRepo;
    private final UserRepository         userRepo;
    private final SeatLockService        seatLockSvc;
    private final PaymentService         paymentSvc;
    private final WalletService          walletSvc;
    private final ApplicationEventPublisher events;
    private final IdempotencyService     idempotencySvc;
    private final AuditService           audit;
    private final PnrGenerator           pnrGen;

    /**
     * Full booking creation flow:
     * 1. Validate idempotency key (replay protection)
     * 2. Validate seats are still Redis-locked by this user
     * 3. Create booking record in DB
     * 4. Initiate Paystack payment
     * 5. Return payment URL to client
     *
     * ISOLATION = SERIALIZABLE prevents phantom reads during seat validation.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public BookingResponse createBooking(CreateBookingRequest req, UUID userId,
                                          String idempotencyKey) {
        // 1. Idempotency guard
        Optional<BookingResponse> cached =
            idempotencySvc.get(idempotencyKey, BookingResponse.class);
        if (cached.isPresent()) {
            log.info("Returning idempotent response for key {}", idempotencyKey);
            return cached.get();
        }

        // 2. Verify Redis locks are still held by this user
        boolean locksValid = seatLockSvc.verifyLocksHeld(
            req.scheduleId(), req.seatNumbers(), userId);
        if (!locksValid)
            throw new SeatLockException("Seat lock expired or does not belong to you. Please re-select seats.");

        // 3. Compute fare server-side — NEVER trust client-supplied price
        long totalAmount = calculateTotalFare(req.scheduleId(), req.seatNumbers());

        // 4. Persist booking
        String pnr = pnrGen.generate();
        Booking booking = Booking.builder()
            .user(userRef(userId))
            .scheduleId(req.scheduleId())
            .pnr(pnr)
            .totalAmount(totalAmount)
            .idempotencyKey(idempotencyKey)
            .expiresAt(Instant.now().plus(15, ChronoUnit.MINUTES))
            .build();
        booking.startPayment();
        Booking saved = bookingRepo.save(booking);

        // 5. Save seat associations
        List<Seat> seats = seatRepo.findBySeatNumbersAndScheduleId(
            req.seatNumbers(), req.scheduleId());
        seats.forEach(seat -> bsRepo.save(
            BookingSeat.builder().booking(saved).seat(seat).build()));

        // 6. Initiate Paystack payment
        PaystackInitResponse paystackResp = paymentSvc.initiatePaystack(
            saved, userRef(userId), idempotencyKey);

        BookingResponse response = BookingResponse.builder()
            .bookingId(saved.getId())
            .pnr(pnr)
            .status(saved.getStatus())
            .totalAmountKobo(totalAmount)
            .totalAmountNgn(CurrencyUtil.koboToNaira(totalAmount))
            .paymentUrl(paystackResp.authorizationUrl())
            .paymentReference(paystackResp.reference())
            .expiresAt(saved.getExpiresAt())
            .build();

        // 7. Cache for idempotency replay (24h)
        idempotencySvc.store(idempotencyKey, response, Duration.ofHours(24));

        audit.log("BOOKING_CREATED", "bookings", saved.getId(), userId,
                  Map.of("pnr", pnr, "seats", req.seatNumbers(), "amount", totalAmount));
        return response;
    }

    /**
     * Called by webhook handler after Paystack payment confirmed.
     * Idempotent: calling multiple times is safe.
     */
    @Transactional
    public void confirmBooking(UUID bookingId) {
        Booking booking = bookingRepo.findById(bookingId)
            .orElseThrow(() -> new BookingException("Booking not found: " + bookingId));

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            log.warn("Booking {} already confirmed — ignoring duplicate confirmation", bookingId);
            return;
        }

        booking.confirm();
        bookingRepo.save(booking);

        // Permanently mark seats as BOOKED in DB
        List<String> seatNumbers = bsRepo.findSeatNumbersByBookingId(bookingId);
        seatLockSvc.confirmSeats(booking.getScheduleId(), seatNumbers);

        // Decrement available_seats on schedule
        scheduleRepo.decrementAvailableSeats(booking.getScheduleId(), seatNumbers.size());

        // Async: generate ticket + send SMS/email
        events.publishEvent(new BookingConfirmedEvent(this, booking));

        audit.log("BOOKING_CONFIRMED", "bookings", bookingId, null,
                  Map.of("scheduleId", booking.getScheduleId()));
    }

    @Transactional
    public void cancelBooking(UUID bookingId, UUID userId, String reason) {
        Booking booking = bookingRepo.findById(bookingId)
            .orElseThrow(() -> new BookingException("Booking not found"));

        if (!booking.getUser().getId().equals(userId))
            throw new UnauthorizedException("Cannot cancel another user's booking");

        boolean wasConfirmed = booking.getStatus() == BookingStatus.CONFIRMED;
        booking.cancel();
        booking.setCancellationReason(reason);
        bookingRepo.save(booking);

        // Release seat locks if still pending
        if (!wasConfirmed) {
            List<String> seatNumbers = bsRepo.findSeatNumbersByBookingId(bookingId);
            seatLockSvc.releaseSeats(booking.getScheduleId(), seatNumbers);
        }

        // Initiate refund if payment was made
        if (wasConfirmed) {
            walletSvc.creditRefund(userId, booking.getTotalAmount(),
                "Refund for booking " + booking.getPnr());
            booking.refund();
            bookingRepo.save(booking);
        }

        events.publishEvent(new BookingCancelledEvent(this, booking));
    }

    private long calculateTotalFare(UUID scheduleId, List<String> seatNumbers) {
        return scheduleRepo.findById(scheduleId).orElseThrow().getBasePrice() * seatNumbers.size();
    }

    private User userRef(UUID userId) {
        return userRepo.getReferenceById(userId);
    }
}
