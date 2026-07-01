package com.busgo.ticket.service;

import com.busgo.booking.domain.Booking;
import com.busgo.booking.domain.BookingStatus;
import com.busgo.booking.repository.BookingRepository;
import com.busgo.common.exception.ResourceNotFoundException;
import com.busgo.ticket.domain.Ticket;
import com.busgo.ticket.dto.TicketValidationResult;
import com.busgo.ticket.repository.TicketRepository;
import com.busgo.config.BusGoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class TicketService {

    private final TicketRepository  ticketRepo;
    private final BookingRepository bookingRepo;
    private final QrCodeService     qrSvc;
    private final MinioService      minioSvc;
    private final QrTokenService      tokenSvc;

    /**
     * Issues a ticket after booking is confirmed.
     * Fully idempotent — calling twice returns the same ticket.
     */
    @Transactional
    @Retryable(maxAttempts = 5, backoff = @Backoff(delay = 1000, multiplier = 2))
    public Ticket issueTicket(Booking booking) {
        // Idempotency: if ticket already exists, return it
        return ticketRepo.findByBookingId(booking.getId()).orElseGet(() -> {
            String ticketRef = "BG" + RandomStringUtils.randomAlphanumeric(8).toUpperCase();

            // QR token is a signed JWT containing ticketRef + bookingId
            // Signed with JWT secret so scanner can verify without DB call
            String qrToken = tokenSvc.issueQrToken(ticketRef, booking.getId());

            // Generate QR image
            byte[] qrImageBytes = qrSvc.generateQrPng(qrToken, 400);

            // Upload to MinIO
            String qrPath  = "tickets/qr/" + ticketRef + ".png";
            String qrUrl   = minioSvc.upload(qrPath, qrImageBytes, "image/png");

            Ticket ticket = Ticket.builder()
                .booking(booking)
                .ticketRef(ticketRef)
                .qrToken(qrToken)
                .qrImageUrl(qrUrl)
                .issuedAt(Instant.now())
                .build();

            Ticket saved = ticketRepo.save(ticket);
            log.info("Ticket {} issued for booking {}", ticketRef, booking.getPnr());
            return saved;
        });
    }

    /**
     * Validates a ticket QR code at the bus terminal.
     * Verifies JWT signature first, then checks DB status.
     */
    @Transactional
    public TicketValidationResult validateTicket(String qrToken) {
        // Step 1: Verify JWT signature (fast — no DB call)
        TicketValidationResult verifyRes = tokenSvc.verifyQrToken(qrToken);
        if (!verifyRes.isValid()) {
            return TicketValidationResult.invalid("Invalid or tampered QR code");
        }

        // Step 2: DB check
        Ticket ticket = ticketRepo.findByQrToken(qrToken)
            .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));

        if (ticket.isUsed())
            return TicketValidationResult.invalid("Ticket already used at "
                + ticket.getUsedAt());

        Booking booking = ticket.getBooking();
        if (booking.getStatus() != BookingStatus.CONFIRMED)
            return TicketValidationResult.invalid("Booking is not confirmed");

        // Step 3: Mark used (single-use QR)
        ticket.setUsed(true);
        ticket.setUsedAt(Instant.now());
        ticketRepo.save(ticket);

        return TicketValidationResult.valid(ticket, booking);
    }
}
