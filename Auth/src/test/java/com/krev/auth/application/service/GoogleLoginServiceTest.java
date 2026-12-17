package com.krev.auth.application.service;

import com.krev.auth.application.exceptions.InvalidExternalIdentityException;
import com.krev.auth.application.port.out.TokenGeneratorUseCase;
import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleLoginServiceTest {
    @Mock
    UserRepositoryAdapter userRepository;

    @Mock
    TokenGeneratorUseCase tokenGenerator;

    @InjectMocks
    GoogleLoginService service;

    @Test
    void createsPasswordlessAccountAndReturnsApplicationTokens() {
        when(userRepository.findByGoogleSubject("google-sub")).thenReturn(null);
        when(userRepository.findByEmail("person@example.com")).thenReturn(null);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            return new User(
                    1L,
                    user.getUsername(),
                    user.getPassword(),
                    user.getEmail(),
                    user.getBalance(),
                    user.getGoogleSubject()
            );
        });
        when(tokenGenerator.generateToken(1L)).thenReturn("access-token");
        when(tokenGenerator.generateRefreshToken(1L)).thenReturn("refresh-token");

        var result = service.execute("google-sub", "person@example.com", true, "Person Name");

        assertEquals("access-token", result.token());
        assertEquals("refresh-token", result.refreshToken());

        var savedUser = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertNull(savedUser.getValue().getPassword());
        assertEquals("google-sub", savedUser.getValue().getGoogleSubject());
    }

    @Test
    void linksVerifiedGoogleAccountToExistingUserWithSameEmail() {
        User existingUser = new User(1L, "person", "encoded-password", "person@example.com");
        when(userRepository.findByGoogleSubject("google-sub")).thenReturn(null);
        when(userRepository.findByEmail("person@example.com")).thenReturn(existingUser);
        when(userRepository.save(existingUser)).thenReturn(existingUser);
        when(tokenGenerator.generateToken(1L)).thenReturn("access-token");
        when(tokenGenerator.generateRefreshToken(1L)).thenReturn("refresh-token");

        service.execute("google-sub", "person@example.com", true, "Person Name");

        assertEquals("google-sub", existingUser.getGoogleSubject());
        verify(userRepository).save(existingUser);
    }

    @Test
    void rejectsUnverifiedGoogleEmail() {
        assertThrows(
                InvalidExternalIdentityException.class,
                () -> service.execute("google-sub", "person@example.com", false, "Person")
        );

        verifyNoInteractions(userRepository, tokenGenerator);
    }

    @Test
    void rejectsGoogleIdentityAlreadyLinkedToDifferentAccount() {
        User existingUser = new User(
                1L,
                "person",
                "encoded-password",
                "person@example.com",
                0L,
                "other-google-sub"
        );
        when(userRepository.findByGoogleSubject("google-sub")).thenReturn(null);
        when(userRepository.findByEmail("person@example.com")).thenReturn(existingUser);

        assertThrows(
                InvalidExternalIdentityException.class,
                () -> service.execute("google-sub", "person@example.com", true, "Person")
        );

        verify(userRepository, never()).save(any());
        verifyNoInteractions(tokenGenerator);
    }
}
