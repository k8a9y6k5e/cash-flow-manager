package com.krev.auth.application.service;

import com.krev.auth.application.exceptions.InvalidExternalIdentityException;
import com.krev.auth.application.port.in.GoogleLoginUseCase;
import com.krev.auth.application.port.in.dto.TokenPairDto;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.springframework.stereotype.Component;

@Component
public class GoogleLoginService implements GoogleLoginUseCase {
    private final UserRepositoryAdapter userRepository;
    private final TokenGeneratorUseCase tokenGenerator;

    public GoogleLoginService(
            UserRepositoryAdapter userRepository,
            TokenGeneratorUseCase tokenGenerator
    ) {
        this.userRepository = userRepository;
        this.tokenGenerator = tokenGenerator;
    }

    @Override
    public TokenPairDto execute(String googleSubject, String email, Boolean emailVerified, String name) {
        if (googleSubject == null
                || googleSubject.isBlank()
                || email == null
                || email.isBlank()
                || email.indexOf('@') <= 0
                || !Boolean.TRUE.equals(emailVerified)) {
            throw new InvalidExternalIdentityException();
        }

        User user = userRepository.findByGoogleSubject(googleSubject);

        if (user == null) {
            user = userRepository.findByEmail(email);
            if (user == null) {
                user = userRepository.save(new User(
                        null,
                        usernameFrom(name, email),
                        null,
                        email,
                        0L,
                        googleSubject
                ));
            } else {
                if (user.getGoogleSubject() != null
                        && !user.getGoogleSubject().equals(googleSubject)) {
                    throw new InvalidExternalIdentityException();
                }
                user.linkGoogleAccount(googleSubject);
                user = userRepository.save(user);
            }
        }

        return new TokenPairDto(
                tokenGenerator.generateToken(user.getId()),
                tokenGenerator.generateRefreshToken(user.getId())
        );
    }

    private String usernameFrom(String name, String email) {
        if (name != null && !name.isBlank()) {
            return name.trim();
        }

        return email.substring(0, email.indexOf('@'));
    }
}
