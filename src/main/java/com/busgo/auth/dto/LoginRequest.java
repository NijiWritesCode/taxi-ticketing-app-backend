package com.busgo.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank String emailOrPhone,
    @NotBlank String password,
    String deviceInfo
) {}
