package com.busgo.payment.service;

import com.busgo.auth.domain.User;
import com.busgo.booking.domain.Booking;
import com.busgo.payment.dto.PaystackInitResponse;
import com.busgo.payment.dto.PaystackVerifyResponse;

public interface PaymentService {
    PaystackInitResponse initiatePaystack(Booking booking, User user, String idempotencyKey);
    PaystackVerifyResponse verify(String reference);
}
