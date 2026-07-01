package com.busgo.payment.dto;

public record InitiatePaymentResponse(
    String authorizationUrl,
    String reference
) {}
