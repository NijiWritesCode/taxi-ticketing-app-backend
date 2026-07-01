package com.busgo.payment.scheduler;

import com.busgo.payment.domain.Payment;
import com.busgo.payment.domain.PaymentStatus;
import com.busgo.payment.dto.PaystackVerifyResponse;
import com.busgo.payment.repository.PaymentRepository;
import com.busgo.payment.service.PaymentWebhookProcessor;
import com.busgo.payment.service.PaystackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentPollingScheduler {

    private final PaymentRepository paymentRepo;
    private final PaystackService   paystackSvc;
    private final PaymentWebhookProcessor processor;

    /**
     * Fallback for missed Paystack webhooks.
     * Polls Paystack directly for any payments pending > 5 minutes.
     * Runs every 5 minutes.
     */
    @Scheduled(fixedDelay = 300_000)
    public void pollStalePendingPayments() {
        Instant cutoff = Instant.now().minus(5, ChronoUnit.MINUTES);
        List<Payment> stale = paymentRepo.findStalePendingPayments(cutoff);

        stale.forEach(payment -> {
            try {
                PaystackVerifyResponse resp = paystackSvc.verify(payment.getReference());
                if ("success".equals(resp.status())) {
                    processor.processManualVerification(payment, resp);
                } else if ("failed".equals(resp.status())) {
                    payment.setStatus(PaymentStatus.FAILED);
                    paymentRepo.save(payment);
                }
            } catch (Exception e) {
                log.warn("Polling failed for ref {}: {}", payment.getReference(), e.getMessage());
            }
        });
    }
}
