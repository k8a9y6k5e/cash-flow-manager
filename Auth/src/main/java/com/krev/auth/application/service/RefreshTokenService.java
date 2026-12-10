package com.krev.auth.application.service;

import com.krev.auth.application.exceptions.InvalidRefreshTokenException;
import com.krev.auth.application.exceptions.UserNotFoundException;
import com.krev.auth.application.port.in.RefreshTokenUseCase;
import com.krev.auth.application.port.in.dto.TokenPairDto;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import org.springframework.stereotype.Component;

@Component
public class RefreshTokenService implements RefreshTokenUseCase {
    private final TokenGeneratorUseCase tokenGenerator;
    private final UserRepositoryAdapter userRepository;

    public RefreshTokenService(
            TokenGeneratorUseCase tokenGenerator,
            UserRepositoryAdapter userRepository
    ) {
        this.tokenGenerator = tokenGenerator;
        this.userRepository = userRepository;
    }

    @Override
    public TokenPairDto execute(String refreshToken) {
        Long userId = tokenGenerator.getUserIdFromRefreshToken(refreshToken);

        try {
            userRepository.findById(userId);
        } catch (UserNotFoundException exception) {
            throw new InvalidRefreshTokenException(exception);
        }

        return new TokenPairDto(
                tokenGenerator.generateToken(userId),
                refreshToken
        );
    }
}
