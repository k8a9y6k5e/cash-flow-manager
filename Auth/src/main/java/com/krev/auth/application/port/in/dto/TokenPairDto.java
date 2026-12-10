package com.krev.auth.application.port.in.dto;

public record TokenPairDto(
        String token,
        String refreshToken
) {
}
