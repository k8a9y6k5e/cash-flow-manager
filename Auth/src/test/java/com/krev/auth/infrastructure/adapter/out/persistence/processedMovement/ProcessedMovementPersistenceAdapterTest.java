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
        when(repository.existsById("move-1")).thenReturn(true);

        assertTrue(adapter.exists("move-1"));

        verify(repository).existsById("move-1");
    }

    @Test
    void persistsProcessedIdAndTimestamp() {
        adapter.markProcessed("move-1");

        ArgumentCaptor<ProcessedMovementJpaEntity> captor =
                ArgumentCaptor.forClass(ProcessedMovementJpaEntity.class);

        verify(repository).save(captor.capture());

        assertEquals("move-1", captor.getValue().getMovementId());
        assertNotNull(captor.getValue().getProcessedAt());
    }
}