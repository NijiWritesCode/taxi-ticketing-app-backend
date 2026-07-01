package com.busgo.notification.service;

import com.busgo.common.util.PhoneNumberUtil;
import com.busgo.config.BusGoProperties;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

/**
 * Sends SMS via Africa's Talking (https://africastalking.com/sms).
 *
 * <p>Africa's Talking supports all Nigerian networks (MTN, Airtel, Glo, 9mobile),
 * offers a completely free sandbox environment, and has no upfront costs.</p>
 *
 * <p>API contract: POST https://api.africastalking.com/version1/messaging
 * with {@code application/x-www-form-urlencoded} body.</p>
 *
 * <p>Audit fixes applied:
 * <ul>
 *   <li>#4 — Added proper {@code Content-Type} and {@code Accept} headers.</li>
 *   <li>#2 — RestTemplate injected as a Spring bean (see RestTemplateConfig).</li>
 *   <li>AT  — Replaced Termii URL/payload with Africa's Talking format.</li>
 * </ul></p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SmsService {

    private static final String AT_SMS_URL =
        "https://api.africastalking.com/version1/messaging";

    private final RestTemplate    restTemplate;
    private final BusGoProperties props;

    /**
     * Sends an SMS to a Nigerian phone number via Africa's Talking.
     *
     * <p>This method is fire-and-forget: it runs on the {@code notificationExecutor}
     * thread pool and is automatically retried by Resilience4j on transient failures.</p>
     *
     * @param phone   raw phone number (will be normalised to +234...)
     * @param message SMS body text
     */
    @Async("notificationExecutor")
    @Retry(name = "smsRetry")
    public void send(String phone, String message) {
        String normalized = PhoneNumberUtil.toInternational(phone);

        // Africa's Talking requires application/x-www-form-urlencoded (not JSON)
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Accept", MediaType.APPLICATION_JSON_VALUE);
        headers.set("apiKey", props.getNotification().getSms().getApiKey());

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("username", props.getNotification().getSms().getUsername()); // "sandbox" in dev
        body.add("to",       normalized);
        body.add("message",  message);
        body.add("from",     props.getNotification().getSms().getSenderId());  // "BusGo"

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForObject(AT_SMS_URL, entity, String.class);
            log.info("SMS sent to {}", PhoneNumberUtil.mask(normalized));
        } catch (Exception e) {
            log.error("SMS failed to {}: {}", PhoneNumberUtil.mask(normalized), e.getMessage());
            throw e;
        }
    }
}
