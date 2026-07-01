package com.busgo.payment.controller;

import com.busgo.payment.dto.PaystackWebhookPayload;
import com.busgo.payment.service.PaymentWebhookProcessor;
import com.busgo.payment.service.WebhookVerificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/webhook")
@RequiredArgsConstructor
@Slf4j
public class PaystackWebhookController {

    private final WebhookVerificationService  verifier;
    private final PaymentWebhookProcessor     processor;
    private final ObjectMapper                objectMapper;

    /**
     * Paystack webhook receiver.
     *
     * Processing order (ORDER IS MANDATORY):
     *   1. Verify HMAC signature — reject if invalid
     *   2. Return HTTP 200 immediately — Paystack retries on non-200
     *   3. Process asynchronously — never block the webhook response
     *
     * Note: We return 200 even if processing fails internally so
     * Paystack stops retrying. All actual failures are handled internally
     * with retries and alerting.
     */
    @PostMapping("/paystack")
    public ResponseEntity<Void> handle(
            @RequestHeader(value = "x-paystack-signature", required = false) String signature,
            @RequestBody String rawPayload) {

        // Step 1: Verify signature BEFORE parsing body
        if (signature == null || !verifier.verifyPaystackSignature(rawPayload, signature)) {
            log.warn("Rejected Paystack webhook: invalid or missing signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Step 2: Parse event
        PaystackWebhookPayload event;
        try {
            event = objectMapper.readValue(rawPayload, PaystackWebhookPayload.class);
        } catch (JsonProcessingException e) {
            log.error("Could not parse Paystack webhook payload: {}", e.getMessage());
            return ResponseEntity.ok().build();   // Return 200 anyway to stop retries
        }

        // Step 3: Process asynchronously — return 200 NOW to Paystack
        processor.process(event, rawPayload);

        return ResponseEntity.ok().build();
    }
}
