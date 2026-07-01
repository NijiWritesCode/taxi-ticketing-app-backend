package com.busgo.common.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Provides idempotency guarantees for expensive, non-repeatable operations
 * (e.g. booking creation) using Redis as a short-lived response cache.
 *
 * <p>Audit fix #8: {@link ObjectMapper} is now injected as a Spring-managed singleton
 * rather than constructed on every call. This ensures:
 * <ul>
 *   <li>The globally configured {@code JavaTimeModule} is present, fixing
 *       {@code InvalidDefinitionException} for {@code Instant} fields in
 *       {@code BookingResponse}.</li>
 *   <li>The expensive class-loading cost of ObjectMapper construction is paid
 *       once at startup, not per request.</li>
 * </ul></p>
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final StringRedisTemplate redis;
    private final ObjectMapper        objectMapper;  // Spring auto-configures with JavaTimeModule

    /**
     * Acquires a distributed lock for the given idempotency key.
     *
     * @return {@code true} if the lock was acquired (first caller), {@code false} if already held
     */
    public boolean lock(String key, Duration ttl) {
        Boolean acquired = redis.opsForValue().setIfAbsent("idem:" + key, "locked", ttl);
        return acquired != null && acquired;
    }

    /**
     * Releases the lock (e.g. on error, before storing the final response).
     */
    public void unlock(String key) {
        redis.delete("idem:" + key);
    }

    /**
     * Retrieves a previously cached idempotent response, if present.
     *
     * @param key   idempotency key
     * @param clazz expected response type
     * @return the cached response, or {@code Optional.empty()} if not cached
     */
    public <T> Optional<T> get(String key, Class<T> clazz) {
        String json = redis.opsForValue().get("idem_resp:" + key);
        if (json == null) return Optional.empty();
        try {
            return Optional.ofNullable(objectMapper.readValue(json, clazz));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Stores a response in Redis so replayed requests return the same result.
     *
     * @param key      idempotency key
     * @param response the response object to cache
     * @param ttl      how long to cache (typically 24 h)
     */
    public void store(String key, Object response, Duration ttl) {
        try {
            String json = objectMapper.writeValueAsString(response);
            redis.opsForValue().set("idem_resp:" + key, json, ttl);
        } catch (Exception e) {
            // Non-fatal: worst case the next request is re-processed, not silently wrong
        }
    }
}
