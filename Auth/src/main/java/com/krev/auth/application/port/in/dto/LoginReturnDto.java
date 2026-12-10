package com.krev.auth.application.port.in.dto;

public record LoginReturnDto(
        String token,
        String refreshToken
) {
    public LoginReturnDto(String token) {
        this(token, null);
    }
}
