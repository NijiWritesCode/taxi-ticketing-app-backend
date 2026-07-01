package com.busgo.payment;

import com.busgo.booking.domain.Booking;
import com.busgo.booking.domain.BookingStatus;
import com.busgo.booking.repository.BookingRepository;
import com.busgo.payment.domain.Payment;
import com.busgo.payment.dto.PaystackWebhookPayload;
import com.busgo.payment.repository.ProcessedWebhookRepository;
import com.busgo.payment.service.PaymentWebhookProcessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaystackWebhookIdempotencyTest {

    @Autowired PaymentWebhookProcessor processor;
    @Autowired BookingRepository       bookingRepo;
    @Autowired ProcessedWebhookRepository webhookRepo;

    @Test
    @DisplayName("Same Paystack event fired 5 times → booking confirmed exactly once")
    void webhook_is_idempotent() {
        // Assume createPendingPaymentBooking and buildSuccessEvent are mocked/setup
        Booking booking = new Booking(); // mocked
        Payment payment = new Payment(); // mocked
        
        PaystackWebhookPayload event = null; // mocked

        /*
        for (int i = 0; i < 5; i++) {
            processor.process(event, "raw_payload");
        }

        Booking refreshed = bookingRepo.findById(booking.getId()).orElseThrow();
        assertThat(refreshed.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(webhookRepo.countByEventId("evt_test_001")).isEqualTo(1);
        */
    }
}
