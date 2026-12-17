package com.krev.auth.application.service;

import com.krev.auth.application.port.in.dto.*;
import com.krev.auth.application.port.out.*;
import com.krev.auth.application.exceptions.InvalidCredentialsException;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserLoginServiceTest {
    @Mock
    UserRepositoryAdapter repository;

    @Mock
    TokenGeneratorUseCase tokenGenerator;

    @InjectMocks
    UserLoginService service;

    @Test
    void authenticatesByEmailAndReturnsToken() {
        when(repository.findByEmail("test@example.com")).thenReturn(user());
        when(tokenGenerator.generateToken(1L)).thenReturn("jwt");
        when(tokenGenerator.generateRefreshToken(1L)).thenReturn("refresh");

        var result = service.execute(new LoginDto("test@example.com", null, "password123"));
        assertEquals("jwt", result.token());
        assertEquals("refresh", result.refreshToken());

        verify(repository, never()).findByUsername(anyString());
        verify(tokenGenerator).generateToken(1L);
        verify(tokenGenerator).generateRefreshToken(1L);
    }

    @Test
    void authenticatesByUsernameWhenEmailIsAbsent() {
        when(repository.findByUsername("test")).thenReturn(user());
        when(tokenGenerator.generateToken(1L)).thenReturn("jwt");
        when(tokenGenerator.generateRefreshToken(1L)).thenReturn("refresh");

        var result = service.execute(new LoginDto(null, "test", "password123"));
        assertEquals("jwt", result.token());
        assertEquals("refresh", result.refreshToken());

        verify(repository).findByUsername("test");
    }

    @Test
    void rejectsInvalidPasswordAndMissingLoginIdentifier() {
        when(repository.findByEmail("test@example.com")).thenReturn(user());

        assertThrows(
                InvalidCredentialsException.class,
                () -> service.execute(new LoginDto("test@example.com", null, "wrong-pass"))
        );

        assertThrows(
                InvalidCredentialsException.class,
                () -> service.execute(new LoginDto(null, " ", "password123"))
        );

        verify(tokenGenerator, never()).generateToken(any());
    }

    @Test
    void rejectsPasswordLoginForPasswordlessGoogleAccount() {
        when(repository.findByEmail("test@example.com"))
                .thenReturn(new User(1L, "test", null, "test@example.com", 0L, "google-sub"));

        assertThrows(
                InvalidCredentialsException.class,
                () -> service.execute(new LoginDto("test@example.com", null, "password123"))
        );

        verifyNoInteractions(tokenGenerator);
    }

    @Test
    void rejectsUnknownEmailAndUsernameWithTheSameCredentialsError() {
        when(repository.findByEmail("missing@example.com")).thenReturn(null);

        assertThrows(
                InvalidCredentialsException.class,
                () -> service.execute(new LoginDto("missing@example.com", null, "password123"))
        );
        assertThrows(
                InvalidCredentialsException.class,
                () -> service.execute(new LoginDto(null, "missing", "password123"))
        );

        verify(tokenGenerator, never()).generateToken(any());
    }

    private User user() {
        return new User(
                1L,
                "test",
                new BCryptPasswordEncoder().encode("password123"),
                "test@example.com"
        );
    }
}