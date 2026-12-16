package com.krev.auth.application.service;

import com.krev.auth.application.port.in.UserLoginUseCase;
import com.krev.auth.application.port.in.dto.LoginDto;
import com.krev.auth.application.port.in.dto.TokenPairDto;
import com.krev.auth.application.exceptions.InvalidCredentialsException;
import com.krev.auth.application.exceptions.UserNotFoundException;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserLoginService implements UserLoginUseCase {
    private final UserRepositoryAdapter userRepository;

    private final PasswordEncoder passwordEncoder;

    private final TokenGeneratorUseCase tokenGenerator;

    public UserLoginService(
            UserRepositoryAdapter userRepository,
            TokenGeneratorUseCase tokenGenerator
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.tokenGenerator = tokenGenerator;
    }

    @Override
    public TokenPairDto execute(LoginDto body) {
        User user = findUser(body.username(), body.email());

        if (body.password() == null
                || user.getPassword() == null
                || !passwordEncoder.matches(body.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        return new TokenPairDto(
                tokenGenerator.generateToken(user.getId()),
                tokenGenerator.generateRefreshToken(user.getId())
        );
    }

    private User findUser(String username, String email) {
        User user;
        if(email != null && !email.isBlank()){
            user = userRepository.findByEmail(email);
        } else if (username != null && !username.isBlank()){
            try {
                user = userRepository.findByUsername(username);
            } catch (UserNotFoundException exception) {
                throw new InvalidCredentialsException();
            }
        } else {
            throw new InvalidCredentialsException();
        }

        if (user == null) {
            throw new InvalidCredentialsException();
        }

        return user;
    }
}
