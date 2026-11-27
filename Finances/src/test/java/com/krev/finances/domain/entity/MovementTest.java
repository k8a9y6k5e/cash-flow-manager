package com.krev.finances.domain.entity;

import com.krev.finances.domain.exceptions.DomainEntityException;
import com.krev.finances.domain.valueobject.MovementType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MovementTest {
    @Test
    void createsMovementWithPositiveAmountAndAllFields() {
        LocalDate date = LocalDate.of(2026, 6, 15);

        Movement movement = new Movement(1L, MovementType.EXPENSE, 75L, date, "groceries", 12L);

        assertEquals(1L, movement.getId());
        assertEquals(MovementType.EXPENSE, movement.getType());
        assertEquals(75L, movement.getAmount());
        assertEquals(date, movement.getDate());
        assertEquals("groceries", movement.getDescription());
        assertEquals(12L, movement.getUserId());
    }

    @Test
    void rejectsNullZeroAndNegativeAmounts() {
        assertThrows(DomainEntityException.class, () -> new Movement(MovementType.INCOME, null, null, 1L));
        assertThrows(DomainEntityException.class, () -> new Movement(MovementType.INCOME, 0L, null, 1L));
        assertThrows(DomainEntityException.class, () -> new Movement(MovementType.INCOME, -1L, null, 1L));
    }
}
