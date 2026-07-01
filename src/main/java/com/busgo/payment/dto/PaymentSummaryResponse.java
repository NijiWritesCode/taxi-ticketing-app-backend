package com.busgo.payment.dto;

import java.util.UUID;

public record PaymentSummaryResponse(
    UUID paymentId,
    String reference,
    Long amount,
    String status
) {}
