package com.busgo.security;

import io.jsonwebtoken.Claims;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class UserPrincipal {
    private final UUID userId;
    private final Claims claims;
}
