package com.krev.auth.infrastructure.controller.dto;

public record TokenPairResponse(
        String token,
        String refreshToken
) {
}
