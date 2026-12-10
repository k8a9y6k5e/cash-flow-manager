package com.krev.auth.infrastructure.controller.mapper;

import com.krev.auth.application.port.in.dto.LoginDto;
import com.krev.auth.application.port.in.dto.TokenPairDto;
import com.krev.auth.application.port.in.dto.RegisterDto;
import com.krev.auth.infrastructure.controller.dto.LoginUserRequest;
import com.krev.auth.infrastructure.controller.dto.RegisterUserRequest;
import com.krev.auth.infrastructure.controller.dto.TokenPairResponse;

public class AuthMapper {
    public RegisterDto toApplication(RegisterUserRequest request) {
        return new RegisterDto(
                request.username(),
                request.email(),
                request.password()
        );
    }

    public LoginDto toApplication(LoginUserRequest request) {
        return new LoginDto(
                request.email(),
                request.username(),
                request.password()
        );
    }

    public TokenPairResponse toController(TokenPairDto body) {
        return new TokenPairResponse(
                body.token(),
                body.refreshToken()
        );
    }
}
