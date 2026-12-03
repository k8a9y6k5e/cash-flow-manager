package com.krev.auth.infrastructure.adapter.out.persistence.processedMovement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcessedMovementPersistenceAdapterTest {

    @Mock
    ProcessedMovementJpaRepository repository;

    @InjectMocks
    ProcessedMovementPersistenceAdapter adapter;

    @Test
    void checksProcessedId() {
        when(repository.existsById(1L)).thenReturn(true);

        assertTrue(adapter.exists(1L));

        verify(repository).existsById(1L);
    }

    @Test
    void persistsProcessedIdAndTimestamp() {
        adapter.markProcessed(1L);

        ArgumentCaptor<ProcessedMovementJpaEntity> captor =
                ArgumentCaptor.forClass(ProcessedMovementJpaEntity.class);

        verify(repository).save(captor.capture());

        assertEquals(1L, captor.getValue().getMovementId());
        assertNotNull(captor.getValue().getProcessedAt());
    }
}