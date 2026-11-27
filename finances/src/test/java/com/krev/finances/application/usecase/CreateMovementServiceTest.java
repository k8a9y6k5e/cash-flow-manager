package com.krev.finances.application.usecase;

import com.krev.finances.application.dto.CreateMovementDto;
import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import com.krev.finances.application.port.out.MovementConfirmationPublisher;
import com.krev.finances.application.port.out.MovementRepositoryPort;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.domain.exceptions.DomainEntityException;
import com.krev.finances.domain.valueobject.MovementType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateMovementServiceTest {
    @Mock
    private MovementRepositoryPort repository;

    @Mock
    private MovementConfirmationPublisher publisher;

    @InjectMocks
    private CreateMovementService service;

    @Test
    void savesMovementAndPublishesConfirmation() {
        CreateMovementDto request = new CreateMovementDto(MovementType.INCOME, 100L, "salary", 42L);
        Movement saved = new Movement(1L, MovementType.INCOME, 100L, "salary", 42L);
        when(repository.save(any(Movement.class))).thenReturn(saved);

        Movement result = service.execute(request);

        assertEquals(saved, result);
        InOrder order = inOrder(repository, publisher);
        order.verify(repository).save(any(Movement.class));
        order.verify(publisher).publish(new MovementConfirmatedRequestedEvent("INCOME", 100L, 42L), "1");
    }

    @Test
    void doesNotPersistOrPublishInvalidAmount() {
        CreateMovementDto request = new CreateMovementDto(MovementType.EXPENSE, 0L, null, 42L);

        assertThrows(DomainEntityException.class, () -> service.execute(request));

        verify(repository, never()).save(any());
        verify(publisher, never()).publish(any(), any());
    }
}
