package com.krev.auth.application.service;

import com.krev.auth.application.port.in.dto.*;
import com.krev.auth.application.port.out.*;
import com.krev.auth.application.exceptions.EmailAlreadyInUseException;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserRegisterServiceTest {
    @Mock
    UserRepositoryAdapter repository;

    @Mock
    TokenGeneratorUseCase tokenGenerator;

    @InjectMocks
    UserRegisterService service;

    @Test
    void storesHashedPasswordAndReturnsTokenForSavedUser() {
        RegisterDto request = new RegisterDto("test", "test@example.com", "password123");
        User saved = new User(1L, "test", "stored", "test@example.com");

        when(repository.findByEmail(request.email())).thenReturn(null);
        when(repository.save(any(User.class))).thenReturn(saved);
        when(tokenGenerator.generateToken(1L)).thenReturn("jwt");

        RegisterReturnDto result = service.execute(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());

        assertNotEquals(request.password(), captor.getValue().getPassword());
        assertTrue(new BCryptPasswordEncoder().matches(
                request.password(),
                captor.getValue().getPassword()
        ));
        assertEquals("test", captor.getValue().getUsername());
        assertEquals("test@example.com", captor.getValue().getEmail());
        assertEquals("jwt", result.token());

        verify(tokenGenerator).generateToken(1L);
    }

    @Test
    void rejectsEmailAlreadyInUseWithoutSaving() {
        RegisterDto request = new RegisterDto("test", "test@example.com", "password123");

        when(repository.findByEmail(request.email()))
                .thenReturn(new User(1L, "other", "hash", request.email()));

        EmailAlreadyInUseException error = assertThrows(
                EmailAlreadyInUseException.class,
                () -> service.execute(request)
        );

        assertEquals("Email already used", error.getMessage());
        verify(repository, never()).save(any());
        verify(tokenGenerator, never()).generateToken(any());
    }
}