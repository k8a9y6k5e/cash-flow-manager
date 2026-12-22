package com.krev.finances.infrastructure.persistence;

import com.krev.finances.domain.entity.Movement;
import com.krev.finances.domain.valueobject.MovementType;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementEntity;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementJpaRepository;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementRepositoryAdapter;
import com.krev.finances.infrastructure.configuration.MovementCacheVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovementRepositoryAdapterTest {
    @Mock
    private MovementJpaRepository repository;

    @Mock
    private MovementCacheVersion cacheVersion;

    @InjectMocks
    private MovementRepositoryAdapter adapter;

    @Test
    void mapsMovementToEntityAndSavedEntityBackToDomain() {
        LocalDate date = LocalDate.of(2026, 5, 3);

        Movement movement = new Movement(MovementType.INCOME, 120L, date, "pay", 1L);
        MovementEntity saved = entity(1L, MovementType.INCOME, 120L, date, "pay", 1L);
        when(repository.save(any(MovementEntity.class))).thenReturn(saved);

        Movement result = adapter.save(movement);

        ArgumentCaptor<MovementEntity> captor = ArgumentCaptor.forClass(MovementEntity.class);

        InOrder order = inOrder(repository, cacheVersion);
        order.verify(repository).save(captor.capture());
        order.verify(cacheVersion).invalidate(1L);
        assertEquals(MovementType.INCOME, captor.getValue().getType());
        assertEquals(120L, captor.getValue().getAmount());
        assertEquals(date, captor.getValue().getDate());
        assertEquals("pay", captor.getValue().getDescription());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(1L, result.getId());
        assertEquals(date, result.getDate());
        assertEquals(1L, result.getUserId());
    }

    @Test
    void queriesByInclusiveDateRangeAndUserAndMapsRows() {
        LocalDate start = LocalDate.of(2026, 5, 1);
        LocalDate end = LocalDate.of(2026, 5, 31);

        MovementEntity row = entity(1L, MovementType.EXPENSE, 40L, start, "food", 1L);
        when(repository.findByDateBetweenAndUserId(start, end, 1L)).thenReturn(List.of(row));

        List<Movement> result = adapter.findByDateBetween(start, end, 1L);

        verify(repository).findByDateBetweenAndUserId(start, end, 1L);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(start, result.get(0).getDate());
        assertEquals("food", result.get(0).getDescription());
        assertEquals(1L, result.get(0).getUserId());
    }

    private MovementEntity entity(
            Long id,
            MovementType type,
            Long amount,
            LocalDate date,
            String description,
            Long userId
    ) {
        MovementEntity entity = new MovementEntity();
        entity.setId(id);
        entity.setType(type);
        entity.setAmount(amount);
        entity.setDate(date);
        entity.setDescription(description);
        entity.setUserId(userId);
        return entity;
    }
}
