package com.krev.auth.application.port.in;

import com.krev.auth.application.port.in.dto.RegisterDto;
import com.krev.auth.application.port.in.dto.TokenPairDto;

public interface UserRegisterUseCase {
    public TokenPairDto execute(RegisterDto body);
}
