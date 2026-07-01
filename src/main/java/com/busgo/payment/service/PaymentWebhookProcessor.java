package com.busgo.payment.service;

import com.busgo.booking.service.BookingService;
import com.busgo.common.audit.AuditService;
import com.busgo.common.exception.PaymentException;
import com.busgo.payment.domain.Payment;
import com.busgo.payment.domain.PaymentStatus;
import com.busgo.payment.domain.ProcessedWebhook;
import com.busgo.payment.dto.PaystackVerifyResponse;
import com.busgo.payment.dto.PaystackWebhookPayload;
import com.busgo.payment.repository.PaymentRepository;
import com.busgo.payment.repository.ProcessedWebhookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookProcessor {

    private final ProcessedWebhookRepository webhookRepo;
    private final PaymentRepository          paymentRepo;
    private final BookingService             bookingSvc;
    private final AuditService               audit;

    /**
     * Idempotent payment event processor.
     *
     * Uses event_id from Paystack as the idempotency key.
     * The processed_webhooks table guarantees exactly-once processing.
     */
    @Async("webhookExecutor")
    @Transactional
    public void process(PaystackWebhookPayload event, String rawPayload) {
        String eventId = event.id();

        // Idempotency: have we processed this exact event before?
        if (webhookRepo.existsByEventId(eventId)) {
            log.info("Webhook event {} already processed — skipping", eventId);
            return;
        }

        try {
            if ("charge.success".equals(event.event())) {
                processChargeSuccess(event);
            } else if ("charge.dispute.create".equals(event.event())) {
                log.warn("Dispute raised on payment: {}", event.data().reference());
                // Notify support team
            }

            // Mark as processed AFTER successful handling
            webhookRepo.save(new ProcessedWebhook(eventId, "PAYSTACK", Instant.now(), rawPayload));

        } catch (Exception e) {
            log.error("Webhook processing error for event {}: {}", eventId, e.getMessage(), e);
            // Do NOT re-throw — this runs async; failures are logged and alerted via metrics
        }
    }

    private void processChargeSuccess(PaystackWebhookPayload event) {
        String reference = event.data().reference();

        Payment payment = paymentRepo.findByReference(reference)
            .orElseThrow(() -> new PaymentException("Payment record not found for ref: " + reference));

        // Verify amount matches — prevent partial-payment attacks
        long expectedAmount = payment.getAmount();
        long paidAmount     = event.data().amount();
        if (expectedAmount != paidAmount) {
            log.error("AMOUNT MISMATCH on ref {}: expected {} kobo, received {} kobo",
                      reference, expectedAmount, paidAmount);
            throw new PaymentException("Payment amount mismatch");
        }

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.warn("Payment {} already SUCCESS — skipping", reference);
            return;
        }

        // Update payment
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setChannel(event.data().channel());
        payment.setPaidAt(Instant.now());
        payment.setProviderResponse(event.data().asMap());
        paymentRepo.save(payment);

        // Confirm the booking
        bookingSvc.confirmBooking(payment.getBooking().getId());

        audit.log("PAYMENT_CONFIRMED", "payments", payment.getId(), null,
                  Map.of("reference", reference, "amount", paidAmount));
        log.info("Payment confirmed: ref={}, booking={}", reference, payment.getBooking().getId());
    }

    @Transactional
    public void processManualVerification(Payment payment, PaystackVerifyResponse resp) {
        if (payment.getStatus() == PaymentStatus.SUCCESS) return;

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setChannel(resp.channel());
        payment.setPaidAt(Instant.now());
        payment.setProviderResponse(resp.data());
        paymentRepo.save(payment);

        bookingSvc.confirmBooking(payment.getBooking().getId());
        audit.log("PAYMENT_CONFIRMED_MANUAL", "payments", payment.getId(), null, Map.of("reference", payment.getReference()));
    }
}
