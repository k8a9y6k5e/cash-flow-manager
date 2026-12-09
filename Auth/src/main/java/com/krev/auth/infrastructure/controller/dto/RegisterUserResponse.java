package com.krev.auth.infrastructure.controller.dto;

public record RegisterUserResponse(
        String token,
        String refreshToken
) {
    public RegisterUserResponse(String token) {
        this(token, null);
    }
}
