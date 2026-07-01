package com.busgo.auth.service;

import com.busgo.auth.domain.RefreshToken;
import com.busgo.auth.domain.Role;
import com.busgo.auth.domain.User;
import com.busgo.auth.repository.RefreshTokenRepository;
import com.busgo.config.BusGoProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final BusGoProperties         props;
    private final RefreshTokenRepository  tokenRepo;
    private final RedisTemplate<String, String> redis;

    public String issueAccessToken(User user) {
        Instant now    = Instant.now();
        Instant expiry = now.plus(props.getJwt().getAccessTokenTtlMinutes(), ChronoUnit.MINUTES);

        Set<String> roles = user.getRoles().stream()
                .map(Role::getRoleCode).collect(Collectors.toSet());

        return Jwts.builder()
            .subject(user.getId().toString())
            .claim("email",  user.getEmail())
            .claim("phone",  user.getPhone())
            .claim("roles",  roles)
            .claim("name",   user.getFullName())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .id(UUID.randomUUID().toString())    // jti — used for revocation
            .signWith(getSigningKey())
            .compact();
    }

    @Transactional
    public String issueRefreshToken(User user, String deviceInfo, String ipAddress) {
        // Enforce single active refresh token per device (optional: multi-device = no revoke)
        tokenRepo.revokeByUserAndDevice(user.getId(), deviceInfo);

        String raw    = UUID.randomUUID().toString();
        String hashed = DigestUtils.sha256Hex(raw);

        tokenRepo.save(RefreshToken.builder()
            .user(user)
            .tokenHash(hashed)
            .deviceInfo(deviceInfo)
            .ipAddress(ipAddress)
            .expiresAt(Instant.now().plus(props.getJwt().getRefreshTokenTtlDays(), ChronoUnit.DAYS))
            .build());

        return raw;
    }

    public void revokeAccessToken(String accessToken) {
        // Add jti to Redis blacklist until natural expiry
        try {
            Claims claims   = parseToken(accessToken);
            String jti      = claims.getId();
            Instant expiry  = claims.getExpiration().toInstant();
            Duration remaining = Duration.between(Instant.now(), expiry);
            if (remaining.toMillis() > 0)
                redis.opsForValue().set("revoked_jti:" + jti, "1", remaining);
        } catch (Exception ignored) { /* token already invalid */ }
    }

    public boolean isRevoked(String jti) {
        return Boolean.TRUE.equals(redis.hasKey("revoked_jti:" + jti));
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(props.getJwt().getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
