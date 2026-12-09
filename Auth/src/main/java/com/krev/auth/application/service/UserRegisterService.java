package com.krev.auth.application.service;

import com.krev.auth.application.port.in.UserRegisterUseCase;
import com.krev.auth.application.port.in.dto.RegisterDto;
import com.krev.auth.application.port.in.dto.RegisterReturnDto;
import com.krev.auth.application.exceptions.EmailAlreadyInUseException;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class  UserRegisterService implements UserRegisterUseCase {
    private final UserRepositoryAdapter userRepository;

    private final PasswordEncoder passwordEncoder;

    private final TokenGeneratorUseCase tokenGenerator;

    public UserRegisterService(
            UserRepositoryAdapter userRepository,
            TokenGeneratorUseCase tokenGenerator
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.tokenGenerator = tokenGenerator;
    }

    public RegisterReturnDto execute(RegisterDto body) {
        if(userRepository.findByEmail(body.email()) != null){
            throw new EmailAlreadyInUseException("Email already used");
        }

        String password = passwordEncoder.encode(body.password());

        User user = userRepository.save(createUserValue(body, password));

        return new RegisterReturnDto(
                tokenGenerator.generateToken(user.getId()),
                tokenGenerator.generateRefreshToken(user.getId())
        );
    }

    private User createUserValue(RegisterDto body, String password) {
        return new User(
                body.username(),
                password,
                body.email()
        );
    }
}
