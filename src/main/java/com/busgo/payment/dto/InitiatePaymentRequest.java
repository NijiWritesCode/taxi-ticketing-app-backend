package com.busgo.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record InitiatePaymentRequest(
    @NotBlank String reference
) {}
