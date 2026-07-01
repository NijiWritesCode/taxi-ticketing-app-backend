package com.busgo.payment.service;

import com.busgo.config.BusGoProperties;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.binary.Hex;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class WebhookVerificationService {

    private final BusGoProperties props;

    /**
     * Verifies Paystack webhook signature.
     *
     * Paystack sends:   x-paystack-signature: HMAC-SHA512(rawBody, secretKey)
     *
     * We compute the same HMAC and compare in constant time.
     * If they don't match, the request did not come from Paystack — REJECT IT.
     *
     * This prevents attackers from confirming bookings without paying.
     */
    public boolean verifyPaystackSignature(String rawPayload, String receivedSignature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(
                props.getPaystack().getWebhookSecret().getBytes(StandardCharsets.UTF_8),
                "HmacSHA512"));
            byte[]  computed = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            String  hex      = Hex.encodeHexString(computed);

            // MessageDigest.isEqual does constant-time comparison (timing-attack safe).
            // Both sides are lowercased and explicitly UTF-8 encoded to prevent:
            //   (a) platform-default encoding differences across environments
            //   (b) case-sensitivity mismatches (Paystack sends lowercase hex)
            return MessageDigest.isEqual(
                hex.toLowerCase().getBytes(StandardCharsets.UTF_8),
                receivedSignature.toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
