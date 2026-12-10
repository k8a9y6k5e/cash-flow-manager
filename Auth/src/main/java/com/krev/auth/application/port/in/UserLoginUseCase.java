package com.krev.auth.application.port.in;

import com.krev.auth.application.port.in.dto.LoginDto;
import com.krev.auth.application.port.in.dto.TokenPairDto;

public interface UserLoginUseCase {
    public TokenPairDto execute(LoginDto body);
}
