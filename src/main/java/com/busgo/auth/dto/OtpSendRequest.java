package com.busgo.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpSendRequest(
    @NotBlank @Pattern(regexp = "^(\\+234|0)[789][01]\\d{8}$") String phone
) {}
