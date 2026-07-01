package com.busgo.payment.dto;

public record PaystackInitResponse(
    String authorizationUrl,
    String reference
) {}
