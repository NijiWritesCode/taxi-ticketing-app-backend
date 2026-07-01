package com.busgo.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    @NotBlank @Email String email,
    @NotBlank @Pattern(regexp = "^(\\+234|0)[789][01]\\d{8}$") String phone,
    @NotBlank String password
) {}
