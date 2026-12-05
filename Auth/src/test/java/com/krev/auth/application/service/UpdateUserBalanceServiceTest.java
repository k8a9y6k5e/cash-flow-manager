package com.krev.auth.application.service;

import com.krev.auth.application.exceptions.InvalidMovementIdException;
import com.krev.auth.application.port.out.*;
import com.krev.auth.domain.exceptions.DomainEntityException;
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

        when(processed.exists(1L)).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);
        when(users.save(user)).thenReturn(user);

        service.execute("1", "INCOME", 30L, 1L);

        assertEquals(50L, user.getBalance());

        InOrder order = inOrder(users, processed);
        order.verify(users).save(user);
        order.verify(processed).markProcessed(1L);
    }

    @Test
    void subtractsExpense() {
        User user = user(80L);

        when(processed.exists(1L)).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);
        when(users.save(user)).thenReturn(user);

        service.execute("1", "EXPENSE", 25L, 1L);

        assertEquals(55L, user.getBalance());
        verify(processed).markProcessed(1L);
    }

    @Test
    void ignoresDuplicateWithoutUpdatingUser() {
        when(processed.exists(1L)).thenReturn(true);

        service.execute("1", "INCOME", 30L, 4L);

        verify(users, never()).findById(1L);
        verify(users, never()).save(any());
        verify(processed, never()).markProcessed(anyLong());
    }

    @Test
    void rejectsMissingMovementId() {
        assertThrows(
                InvalidMovementIdException.class,
                () -> service.execute(" ", "INCOME", 1L, 1L)
        );

        assertThrows(
                InvalidMovementIdException.class,
                () -> service.execute("not-a-number", "INCOME", 1L, 1L)
        );

        verify(processed, never()).exists(anyLong());
    }

    @Test
    void doesNotMarkMovementWhenBalanceUpdateFails() {
        User user = user(20L);

        when(processed.exists(1L)).thenReturn(false);
        when(users.findById(1L)).thenReturn(user);

        assertThrows(
                DomainEntityException.class,
                () -> service.execute("1", "TRANSFER", 10L, 1L)
        );

        verify(users, never()).save(any());
        verify(processed, never()).markProcessed(1L);
    }

    private User user(Long balance) {
        return new User(1L, "test", "hash", "test@example.com", balance);
    }
}