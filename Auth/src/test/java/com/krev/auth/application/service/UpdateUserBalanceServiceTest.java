package com.krev.auth.application.service;

import com.krev.auth.application.port.out.*;
import com.krev.auth.domain.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UpdateUserBalanceServiceTest {

    @Mock
    UserRepositoryAdapter users;

    @Mock
    ProcessedMovementRepository processed;

    @InjectMocks
    UpdateUserBalanceService service;

    @Test
    void updatesAndMarksAfterSave() {
        User user = user(20L);

        when(processed.exists("m1")).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);
        when(users.save(user)).thenReturn(user);

        service.execute("m1", "INCOME", 30L, 1L);

        assertEquals(50L, user.getBalance());

        InOrder order = inOrder(users, processed);
        order.verify(users).save(user);
        order.verify(processed).markProcessed("m1");
    }

    @Test
    void subtractsExpense() {
        User user = user(80L);

        when(processed.exists("m1")).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);
        when(users.save(user)).thenReturn(user);

        service.execute("m1", "EXPENSE", 25L, 1L);

        assertEquals(55L, user.getBalance());
        verify(processed).markProcessed("m1");
    }

    @Test
    void ignoresDuplicateWithoutUpdatingUser() {
        when(processed.exists("m1")).thenReturn(true);

        service.execute("m1", "INCOME", 30L, 4L);

        verify(users, never()).findById(1L);
        verify(users, never()).save(any());
        verify(processed, never()).markProcessed(anyString());
    }

    @Test
    void rejectsMissingMovementId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(" ", "INCOME", 1L, 1L)
        );

        verify(processed, never()).exists(anyString());
    }

    @Test
    void doesNotMarkMovementWhenBalanceUpdateFails() {
        User user = user(20L);

        when(processed.exists("m1")).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute("m1", "TRANSFER", 10L, 1L)
        );

        verify(users, never()).save(any());
        verify(processed, never()).markProcessed("m1");
    }

    private User user(Long balance) {
        return new User(1L, "test", "hash", "test@example.com", balance);
    }
}