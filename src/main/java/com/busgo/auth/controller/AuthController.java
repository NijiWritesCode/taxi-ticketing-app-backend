package com.busgo.auth.controller;

import com.busgo.auth.dto.*;
import com.busgo.auth.service.AuthService;
import com.busgo.auth.service.GoogleOAuthService;
import com.busgo.auth.service.OtpService;
import com.busgo.auth.service.TokenService;
import com.busgo.auth.domain.User;
import com.busgo.auth.domain.OtpPurpose;
import com.busgo.common.exception.InvalidOtpException;
import com.busgo.common.response.ApiResponse;
import com.busgo.security.UserPrincipal;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Validated
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService     authSvc;
    private final GoogleOAuthService googleSvc;
    private final OtpService      otpSvc;
    private final TokenService    tokenSvc;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.success(authSvc.register(req));
    }

    @PostMapping("/login")
    @RateLimiter(name = "authLogin")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.success(authSvc.login(req));
    }

    /**
     * Google OAuth endpoint.
     * Receives the Google ID token from the mobile app,
     * verifies it server-side, and issues BusGo JWT tokens.
     */
    @PostMapping("/google")
    public ApiResponse<TokenResponse> googleAuth(@Valid @RequestBody GoogleAuthRequest req) {
        GoogleIdToken.Payload payload = googleSvc.verifyGoogleToken(req.idToken());
        User user = googleSvc.findOrCreateGoogleUser(payload);
        return ApiResponse.success(authSvc.buildTokenResponse(user));
    }

    @PostMapping("/otp/send")
    public ApiResponse<String> sendOtp(@Valid @RequestBody OtpSendRequest req) {
        otpSvc.sendOtp(req.phone(), OtpPurpose.PHONE_VERIFY);
        return ApiResponse.success("OTP sent to " + req.phone());
    }

    @PostMapping("/otp/verify")
    public ApiResponse<TokenResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest req,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        boolean verified = otpSvc.verifyOtp(req.phone(), req.otp(), OtpPurpose.PHONE_VERIFY);
        if (!verified) throw new InvalidOtpException("Invalid OTP");
        authSvc.markPhoneVerified(principal.getUserId(), req.phone());
        return ApiResponse.success(null, "Phone number verified successfully");
    }

    @PostMapping("/refresh-token")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest req) {
        return ApiResponse.success(authSvc.refreshToken(req.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<String> logout(@RequestHeader("Authorization") String authHeader,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        String token = authHeader.replace("Bearer ", "");
        tokenSvc.revokeAccessToken(token);
        authSvc.revokeAllRefreshTokens(principal.getUserId());
        return ApiResponse.success("Logged out successfully");
    }

    @PostMapping("/forgot-password")
    public ApiResponse<String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authSvc.initiatePasswordReset(req.email());
        return ApiResponse.success("Password reset instructions sent to your email");
    }

    @PostMapping("/reset-password")
    public ApiResponse<String> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authSvc.resetPassword(req.token(), req.newPassword());
        return ApiResponse.success("Password reset successfully");
    }
}
