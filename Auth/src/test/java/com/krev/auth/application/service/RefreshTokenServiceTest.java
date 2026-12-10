package com.krev.auth.application.service;

import com.krev.auth.application.exceptions.InvalidRefreshTokenException;
import com.krev.auth.application.exceptions.UserNotFoundException;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {
    @Mock
    TokenGeneratorUseCase tokenGenerator;

    @Mock
    UserRepositoryAdapter userRepository;

    @InjectMocks
    RefreshTokenService service;

    @Test
    void issuesNewAccessTokenForExistingUserAndPreservesRefreshToken() {
        when(tokenGenerator.getUserIdFromRefreshToken("refresh")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(new User(1L, "user", "hash", "user@example.com"));
        when(tokenGenerator.generateToken(1L)).thenReturn("access");

        var result = service.execute("refresh");

        assertEquals("access", result.token());
        assertEquals("refresh", result.refreshToken());
        verify(tokenGenerator).generateToken(1L);
    }

    @Test
    void rejectsRefreshTokenForUnknownUser() {
        when(tokenGenerator.getUserIdFromRefreshToken("refresh")).thenReturn(1L);
        when(userRepository.findById(1L)).thenThrow(new UserNotFoundException("User not found"));

        assertThrows(InvalidRefreshTokenException.class, () -> service.execute("refresh"));
        verify(tokenGenerator, never()).generateToken(any());
    }
}
