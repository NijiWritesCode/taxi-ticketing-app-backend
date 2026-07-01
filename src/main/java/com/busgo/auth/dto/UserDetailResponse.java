package com.busgo.auth.dto;

import com.busgo.auth.domain.User;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record UserDetailResponse(
    UUID id,
    String email,
    String firstName,
    String lastName,
    String phone,
    String status,
    Instant createdAt
) {
    public static UserDetailResponse from(User user) {
        return UserDetailResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .phone(user.getPhone())
            .status(user.getStatus().name())
            .createdAt(user.getCreatedAt())
            .build();
    }
}
