package com.busgo.booking.dto;

import com.busgo.booking.domain.BookingStatus;
import lombok.Builder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record BookingResponse(
    UUID bookingId,
    String pnr,
    BookingStatus status,
    Long totalAmountKobo,
    BigDecimal totalAmountNgn,
    String paymentUrl,
    String paymentReference,
    Instant expiresAt
) {}
