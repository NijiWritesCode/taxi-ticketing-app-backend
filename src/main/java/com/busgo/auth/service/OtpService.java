package com.busgo.auth.service;

import com.busgo.auth.domain.OtpVerification;
import com.busgo.auth.domain.OtpPurpose;
import com.busgo.auth.repository.OtpVerificationRepository;
import com.busgo.common.exception.TooManyAttemptsException;
import com.busgo.common.exception.OtpNotFoundException;
import com.busgo.common.exception.OtpExpiredException;
import com.busgo.common.util.PhoneNumberUtil;
import com.busgo.config.BusGoProperties;
import com.busgo.notification.service.SmsService;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Handles OTP generation, delivery, and verification.
 *
 * <p>Audit fixes applied:
 * <ul>
 *   <li>#18 — Removed dead {@code OTP_ATTEMPTS_KEY} constant and the corresponding
 *       {@code redis.delete(OTP_ATTEMPTS_KEY...)} call; attempts are tracked in the DB
 *       via {@code record.setAttempts()} which is the single source of truth.</li>
 *   <li>#20 — Added phone number validation guard before invoking the SMS provider,
 *       preventing wasted API quota on malformed numbers.</li>
 * </ul></p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    // Redis key for phone-level lockout after too many failed attempts
    private static final String OTP_LOCK_KEY = "otp_locked:%s";

    private final RedisTemplate<String, String> redis;
    private final OtpVerificationRepository     otpRepo;
    private final SmsService                    smsSvc;
    private final BusGoProperties               props;

    /**
     * Generates a 6-digit OTP, persists a BCrypt hash, and sends the plaintext OTP by SMS.
     *
     * <p>Fix #20: phone number is validated before the SMS send to avoid burning API quota
     * on invalid numbers.</p>
     *
     * @throws IllegalArgumentException  if the phone number is not a valid Nigerian number
     * @throws TooManyAttemptsException  if the number is currently locked out
     */
    @RateLimiter(name = "otpRequest")
    public void sendOtp(String phone, OtpPurpose purpose) {
        // Fix #20: validate before normalising to prevent sending to garbage numbers
        if (!PhoneNumberUtil.isValid(phone)) {
            throw new IllegalArgumentException(
                "Invalid Nigerian phone number: " + phone +
                ". Expected format: 08012345678, +2348012345678, or 2348012345678");
        }

        String normalized = PhoneNumberUtil.normalize(phone);

        // Check if number is locked out
        if (Boolean.TRUE.equals(redis.hasKey(OTP_LOCK_KEY.formatted(normalized))))
            throw new TooManyAttemptsException("OTP sending locked for this number");

        String otp    = String.format("%06d", new SecureRandom().nextInt(999999));
        String hashed = BCrypt.hashpw(otp, BCrypt.gensalt(10));

        OtpVerification record = OtpVerification.builder()
            .phone(normalized)
            .otpHash(hashed)
            .purpose(purpose)
            .expiresAt(Instant.now().plus(props.getOtp().getTtlMinutes(), ChronoUnit.MINUTES))
            .build();
        otpRepo.save(record);

        smsSvc.send(normalized,
            "Your BusGo verification code is " + otp +
            ". Valid for " + props.getOtp().getTtlMinutes() + " minutes. Do not share.");

        log.info("OTP sent to {}", masked(normalized));
    }

    /**
     * Verifies a submitted OTP against the stored BCrypt hash.
     *
     * <p>Attempt tracking is done purely in the DB ({@code record.setAttempts()}).
     * The Redis lock key ({@code OTP_LOCK_KEY}) is only used for lockout enforcement,
     * written by {@link #lockPhone(String)} after DB-level max-attempts is breached.</p>
     *
     * @return {@code true} if the OTP matches, {@code false} if it does not
     */
    @Transactional
    public boolean verifyOtp(String phone, String submittedOtp, OtpPurpose purpose) {
        String normalized = PhoneNumberUtil.normalize(phone);

        OtpVerification record = otpRepo
            .findLatestUnusedByPhoneAndPurpose(normalized, purpose)
            .orElseThrow(() -> new OtpNotFoundException("No pending OTP for this number"));

        if (record.isExpired() || record.isUsed())
            throw new OtpExpiredException("OTP has expired or already been used");

        if (record.getAttempts() >= props.getOtp().getMaxAttempts()) {
            lockPhone(normalized);
            throw new TooManyAttemptsException("Too many failed OTP attempts");
        }

        if (!BCrypt.checkpw(submittedOtp, record.getOtpHash())) {
            record.setAttempts(record.getAttempts() + 1);
            otpRepo.save(record);
            return false;
        }

        record.setUsed(true);
        otpRepo.save(record);
        return true;
    }

    private void lockPhone(String phone) {
        redis.opsForValue().set(
            OTP_LOCK_KEY.formatted(phone), "1",
            Duration.ofMinutes(props.getOtp().getLockoutMinutes()));
    }

    private String masked(String phone) {
        return phone.substring(0, 6) + "****" + phone.substring(phone.length() - 3);
    }
}
