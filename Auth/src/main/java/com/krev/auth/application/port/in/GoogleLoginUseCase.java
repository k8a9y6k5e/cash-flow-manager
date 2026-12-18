package com.krev.auth.application.port.in;

import com.krev.auth.application.port.in.dto.TokenPairDto;

public interface GoogleLoginUseCase {
    TokenPairDto execute(String googleSubject, String email, Boolean emailVerified, String name);
}
