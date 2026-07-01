package com.busgo.payment.service;

import com.busgo.auth.domain.User;
import com.busgo.booking.domain.Booking;
import com.busgo.common.exception.PaymentException;
import com.busgo.config.BusGoProperties;
import com.busgo.payment.domain.Payment;
import com.busgo.payment.domain.PaymentStatus;
import com.busgo.payment.dto.PaystackInitResponse;
import com.busgo.payment.dto.PaystackVerifyResponse;
import com.busgo.payment.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaystackService implements PaymentService {

    private static final String INITIALIZE_URL = "/transaction/initialize";
    private static final String VERIFY_URL     = "/transaction/verify/";

    private final RestTemplate      restTemplate;
    private final PaymentRepository paymentRepo;
    private final BusGoProperties   props;

    /**
     * Initializes a Paystack transaction.
     * Returns authorization_url to redirect user and a unique reference.
     */
    @CircuitBreaker(name = "paystackApi")
    @Retry(name = "paystackVerify")
    public PaystackInitResponse initiatePaystack(Booking booking, User user, String idempotencyKey) {
        String reference = "BG-" + System.currentTimeMillis() + "-"
                         + RandomStringUtils.randomAlphanumeric(6).toUpperCase();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email",     user.getEmail());
        body.put("amount",    booking.getTotalAmount());        // Already in kobo
        body.put("currency",  "NGN");
        body.put("reference", reference);
        body.put("metadata", Map.of(
            "booking_id", booking.getId().toString(),
            "pnr",        booking.getPnr(),
            "user_id",    user.getId().toString()
        ));
        body.put("callback_url", props.getPaystack().getCallbackUrl());

        HttpHeaders headers = paystackHeaders();
        ResponseEntity<Map> response = restTemplate.exchange(
            props.getPaystack().getBaseUrl() + INITIALIZE_URL,
            HttpMethod.POST,
            new HttpEntity<>(body, headers),
            Map.class);

        if (!Boolean.TRUE.equals(
                ((Map<?,?>) response.getBody()).get("status")))
            throw new PaymentException("Paystack initialization failed");

        Map<?,?> data = (Map<?,?>) ((Map<?,?>) response.getBody()).get("data");
        String authUrl = (String) data.get("authorization_url");

        // Persist payment record
        paymentRepo.save(Payment.builder()
            .booking(booking)
            .reference(reference)
            .idempotencyKey(idempotencyKey)
            .amount(booking.getTotalAmount())
            .currency("NGN")
            .status(PaymentStatus.PENDING)
            .build());

        log.info("Paystack transaction initialized for booking {}: ref={}",
                 booking.getPnr(), reference);
        return new PaystackInitResponse(reference, authUrl);
    }

    /**
     * Verifies a Paystack transaction by reference.
     * Used as polling fallback if webhook is not received.
     */
    @CircuitBreaker(name = "paystackApi")
    @Retry(name = "paystackVerify")
    public PaystackVerifyResponse verify(String reference) {
        HttpHeaders headers = paystackHeaders();
        ResponseEntity<Map> response = restTemplate.exchange(
            props.getPaystack().getBaseUrl() + VERIFY_URL + reference,
            HttpMethod.GET,
            new HttpEntity<>(headers),
            Map.class);

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.getBody().get("data");
        String   status = (String) data.get("status");
        Long     amount = ((Number) data.get("amount")).longValue();
        String   channel = (String) data.get("channel");

        return new PaystackVerifyResponse(reference, status, amount, channel, data);
    }

    private HttpHeaders paystackHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(props.getPaystack().getSecretKey());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
