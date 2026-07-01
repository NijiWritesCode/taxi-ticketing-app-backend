package com.busgo.payment.dto;

import com.busgo.payment.domain.Payment;

public record PaymentVerifyResponse(
    boolean success,
    String status,
    String message
) {
    public static PaymentVerifyResponse from(Payment payment) {
        return new PaymentVerifyResponse(
            payment.getStatus() == com.busgo.payment.domain.PaymentStatus.SUCCESS,
            payment.getStatus().name(),
            "Payment status: " + payment.getStatus()
        );
    }
}
