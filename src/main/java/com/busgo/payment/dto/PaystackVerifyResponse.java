package com.busgo.payment.dto;

import java.util.Map;

public record PaystackVerifyResponse(
    String reference,
    String status,
    Long amount,
    String channel,
    Map<String, Object> data
) {}
