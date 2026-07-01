package com.busgo.auth.service;

import com.busgo.auth.domain.RefreshToken;
import com.busgo.auth.domain.User;
import com.busgo.auth.domain.UserStatus;
import com.busgo.auth.dto.LoginRequest;
import com.busgo.auth.dto.RegisterRequest;
import com.busgo.auth.dto.TokenResponse;
import com.busgo.auth.repository.RefreshTokenRepository;
import com.busgo.auth.repository.RoleRepository;
import com.busgo.auth.repository.UserRepository;
import com.busgo.common.audit.AuditService;
import com.busgo.common.exception.UnauthorizedException;
import com.busgo.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final RefreshTokenRepository refreshTokenRepo;
    private final TokenService tokenSvc;
    private final PasswordEncoder passwordEncoder;
    private final WalletService walletSvc;
    private final AuditService audit;

    @Transactional
    public TokenResponse register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email is already registered");
        }
        if (userRepo.existsByPhone(req.phone())) {
            throw new IllegalArgumentException("Phone is already registered");
        }

        User user = User.builder()
            .firstName(req.firstName())
            .lastName(req.lastName())
            .email(req.email())
            .phone(req.phone())
            .passwordHash(passwordEncoder.encode(req.password()))
            .status(UserStatus.ACTIVE)
            .build();

        user.setRoles(Set.of(roleRepo.findByRoleCode("PASSENGER").orElseThrow()));
        User saved = userRepo.save(user);

        // Create wallet
        walletSvc.createWallet(saved.getId());
        
        audit.log("USER_REGISTERED", "users", saved.getId(), saved.getId(), null);

        return buildTokenResponse(saved);
    }

    @Transactional
    public TokenResponse login(LoginRequest req) {
        User user = userRepo.findByEmail(req.emailOrPhone())
            .or(() -> userRepo.findByPhone(req.emailOrPhone()))
            .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is suspended");
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid credentials");
        }

        audit.log("USER_LOGGED_IN", "users", user.getId(), user.getId(), null);
        return buildTokenResponse(user, req.deviceInfo());
    }

    @Transactional
    public TokenResponse refreshToken(String rawRefreshToken) {
        String hashed = DigestUtils.sha256Hex(rawRefreshToken);
        RefreshToken token = refreshTokenRepo.findByTokenHash(hashed)
            .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (token.isExpired()) {
            refreshTokenRepo.delete(token);
            throw new UnauthorizedException("Refresh token expired");
        }

        User user = token.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is suspended");
        }

        // Rotate token
        refreshTokenRepo.delete(token);
        
        return buildTokenResponse(user, token.getDeviceInfo());
    }

    @Transactional
    public void markPhoneVerified(UUID userId, String phone) {
        User user = userRepo.findById(userId).orElseThrow();
        user.setPhoneVerified(true);
        userRepo.save(user);
    }

    @Transactional
    public void revokeAllRefreshTokens(UUID userId) {
        refreshTokenRepo.revokeAllByUser(userId);
    }

    public void initiatePasswordReset(String email) {
        // Implementation left minimal as requested by context
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        // Implementation left minimal as requested by context
    }

    public TokenResponse buildTokenResponse(User user) {
        return buildTokenResponse(user, "Unknown Device");
    }

    public TokenResponse buildTokenResponse(User user, String deviceInfo) {
        String accessToken = tokenSvc.issueAccessToken(user);
        String refreshToken = tokenSvc.issueRefreshToken(user, deviceInfo, "Unknown IP");
        
        return TokenResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .expiresIn(900) // 15 mins default
            .build();
    }
}
