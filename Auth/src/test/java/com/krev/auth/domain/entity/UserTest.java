package com.krev.auth.domain.entity;

import com.krev.auth.domain.exceptions.DomainEntityException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void initializesNewUserWithZeroBalance() {
        User user = new User("test", "hashed", "test@example.com");

        assertEquals("test", user.getUsername());
        assertEquals("hashed", user.getPassword());
        assertEquals("test@example.com", user.getEmail());
        assertEquals(0L, user.getBalance());
    }

    @Test
    void restoresExistingUserAndDefaultsNullBalanceToZero() {
        User user = new User(1L, "test", "hashed", "test@example.com", null);

        assertEquals(1L, user.getId());
        assertEquals(0L, user.getBalance());
    }

    @Test
    void rejectsBlankIdentityFields() {
        assertThrows(DomainEntityException.class, () -> new User(" ", "hash", "test@example.com"));
        assertThrows(DomainEntityException.class, () -> new User("test", " ", "test@example.com"));
        assertThrows(DomainEntityException.class, () -> new User("test", "hash", " "));
    }

    @Test
    void allowsPasswordlessUserWithGoogleIdentity() {
        User user = new User(1L, "test", null, "test@example.com", null, "google-sub");

        assertNull(user.getPassword());
        assertEquals("google-sub", user.getGoogleSubject());
        assertEquals(0L, user.getBalance());
    }

    @Test
    void rejectsPasswordlessUserWithoutGoogleIdentity() {
        assertThrows(
                DomainEntityException.class,
                () -> new User(1L, "test", null, "test@example.com", 0L, null)
        );
    }

    @Test
    void appliesIncomeAndExpense() {
        User user = new User(1L, "test", "hash", "test@example.com", 100L);

        user.updateBalance("income", 40L);
        assertEquals(140L, user.getBalance());

        user.updateBalance("EXPENSE", 25L);
        assertEquals(115L, user.getBalance());
    }

    @Test
    void rejectsInvalidMovementOrAmountAndDetectsOverflow() {
        User user = new User(1L, "test", "hash", "test@example.com", Long.MAX_VALUE);

        assertThrows(DomainEntityException.class, () -> user.updateBalance("INCOME", 1L));
        assertThrows(DomainEntityException.class, () -> user.updateBalance("TRANSFER", 1L));
        assertThrows(DomainEntityException.class, () -> user.updateBalance("INCOME", 0L));
        assertThrows(DomainEntityException.class, () -> user.updateBalance("INCOME", null));
    }
}