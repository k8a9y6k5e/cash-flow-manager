package com.krev.auth.infrastructure.adapter.out.persistence.user;

import com.krev.auth.application.exceptions.UserNotFoundException;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {

    @Mock
    UserJpaRepository repository;

    @InjectMocks
    UserPersistenceAdapter adapter;

    @Test
    void savesUserAndMapsGeneratedId() {
        User user = new User("test", "encoded", "test@example.com");

        when(repository.save(any(UserJpaEntity.class))).thenAnswer(invocation -> {
            UserJpaEntity entity = invocation.getArgument(0);
            entity.setId(1L);
            return entity;
        });

        User result = adapter.save(user);

        ArgumentCaptor<UserJpaEntity> captor =
                ArgumentCaptor.forClass(UserJpaEntity.class);

        verify(repository).save(captor.capture());

        assertEquals("test", captor.getValue().getUsername());
        assertEquals("encoded", captor.getValue().getPassword());
        assertEquals("test@example.com", captor.getValue().getEmail());
        assertEquals(0L, captor.getValue().getBalance());
        assertEquals(1L, result.getId());
        assertEquals(0L, result.getBalance());
    }

    @Test
    void preservesCreatedDateWhenUpdatingUser() {
        LocalDateTime createdDate = LocalDateTime.of(2026, 12, 1, 10, 30);
        UserJpaEntity existingEntity = entity(1L, "test", "encoded", "test@example.com", 22L);
        existingEntity.setCreatedDate(createdDate);
        when(repository.findById(1L)).thenReturn(Optional.of(existingEntity));
        when(repository.save(existingEntity)).thenReturn(existingEntity);

        User updatedUser = new User(1L, "updated", "updated-encoded", "test@example.com", 30L);
        adapter.save(updatedUser);

        assertEquals(createdDate, existingEntity.getCreatedDate());
        assertEquals("updated", existingEntity.getUsername());
        assertEquals("updated-encoded", existingEntity.getPassword());
        assertEquals(30L, existingEntity.getBalance());
    }

    @Test
    void findsByIdEmailAndUsername() {
        UserJpaEntity entity = entity(1L, "test", "encoded", "test@example.com", 22L);

        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.findByEmail("test@example.com")).thenReturn(Optional.of(entity));
        when(repository.findByUsername("test")).thenReturn(Optional.of(entity));

        assertEquals(22L, adapter.findById(1L).getBalance());
        assertEquals("test", adapter.findByEmail("test@example.com").getUsername());
        assertEquals("test@example.com", adapter.findByUsername("test").getEmail());
    }

    @Test
    void savesAndFindsGoogleIdentity() {
        User googleUser = new User(1L, "test", null, "test@example.com", 0L, "google-sub");
        UserJpaEntity existingEntity = entity(1L, "test", null, "test@example.com", 0L);
        existingEntity.setGoogleSubject("google-sub");
        when(repository.findById(1L)).thenReturn(Optional.of(existingEntity));
        when(repository.save(existingEntity)).thenReturn(existingEntity);
        when(repository.findByGoogleSubject("google-sub")).thenReturn(Optional.of(existingEntity));

        adapter.save(googleUser);

        assertEquals("google-sub", existingEntity.getGoogleSubject());
        assertEquals("google-sub", adapter.findByGoogleSubject("google-sub").getGoogleSubject());
    }

    @Test
    void returnsNullWhenEmailNotFound() {
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertNull(adapter.findByEmail("missing@example.com"));
    }

    @Test
    void throwsUserNotFoundWhenIdOrUsernameDoesNotExist() {
        when(repository.findById(404L)).thenReturn(Optional.empty());
        when(repository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> adapter.findById(404L));
        assertThrows(UserNotFoundException.class, () -> adapter.findByUsername("missing"));
    }

    @Test
    void throwsUserNotFoundWhenUpdatingMissingUser() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        User missingUser = new User(404L, "test", "encoded", "test@example.com", 0L);

        assertThrows(UserNotFoundException.class, () -> adapter.save(missingUser));
        verify(repository, never()).save(any());
    }

    private UserJpaEntity entity(
            Long id,
            String username,
            String password,
            String email,
            Long balance
    ) {
        UserJpaEntity e = new UserJpaEntity();
        e.setId(id);
        e.setUsername(username);
        e.setPassword(password);
        e.setEmail(email);
        e.setBalance(balance);

        return e;
    }
}