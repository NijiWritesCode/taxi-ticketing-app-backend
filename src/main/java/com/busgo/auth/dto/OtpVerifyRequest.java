package com.busgo.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record OtpVerifyRequest(
    @NotBlank String phone,
    @NotBlank String otp
) {}
