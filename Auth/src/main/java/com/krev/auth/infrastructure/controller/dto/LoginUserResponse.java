package com.krev.auth.infrastructure.controller.dto;

public record LoginUserResponse(
        String token,
        String refreshToken
) {
    public LoginUserResponse(String token) {
        this(token, null);
    }
}
