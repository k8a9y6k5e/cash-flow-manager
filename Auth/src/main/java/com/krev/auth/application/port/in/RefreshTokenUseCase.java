package com.krev.auth.application.port.in;

import com.krev.auth.application.port.in.dto.TokenPairDto;

public interface RefreshTokenUseCase {
    TokenPairDto execute(String refreshToken);
}
