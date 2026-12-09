package com.krev.auth.application.port.in.dto;

public record RegisterReturnDto(
        String token,
        String refreshToken
) {
    public RegisterReturnDto(String token) {
        this(token, null);
    }
}
