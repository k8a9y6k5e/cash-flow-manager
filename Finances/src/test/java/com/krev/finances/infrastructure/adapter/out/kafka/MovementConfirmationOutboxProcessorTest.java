package com.krev.finances.infrastructure.adapter.out.kafka;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import com.krev.finances.application.port.out.MovementConfirmationPublisher;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementConfirmationOutboxEntity;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementConfirmationOutboxJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovementConfirmationOutboxProcessorTest {
    @Mock
    private MovementConfirmationOutboxJpaRepository outboxRepository;

    @Mock
    private MovementConfirmationPublisher publisher;

    @InjectMocks
    private MovementConfirmationOutboxProcessor processor;

    @Test
    void publishesPendingEventAndMarksItAsPublished() {
        MovementConfirmationOutboxEntity event = pendingEvent();
        when(outboxRepository.findTop100ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(event));

        processor.publishPendingEvents();

        verify(publisher).publish(new MovementConfirmatedRequestedEvent("INCOME", 100L, 42L), "1");
        ArgumentCaptor<MovementConfirmationOutboxEntity> savedEvent =
                ArgumentCaptor.forClass(MovementConfirmationOutboxEntity.class);
        verify(outboxRepository).save(savedEvent.capture());
        assertNotNull(savedEvent.getValue().getPublishedAt());
    }

    @Test
    void leavesEventPendingWhenPublishingFails() {
        MovementConfirmationOutboxEntity event = pendingEvent();

        when(outboxRepository.findTop100ByPublishedAtIsNullOrderByIdAsc()).thenReturn(List.of(event));
        doThrow(new IllegalStateException("broker unavailable"))
                .when(publisher)
                .publish(new MovementConfirmatedRequestedEvent("INCOME", 100L, 42L), "1");

        processor.publishPendingEvents();

        verify(outboxRepository, never()).save(event);
    }

    private MovementConfirmationOutboxEntity pendingEvent() {
        MovementConfirmationOutboxEntity event = new MovementConfirmationOutboxEntity(
                new MovementConfirmatedRequestedEvent("INCOME", 100L, 42L),
                "1"
        );
        event.setId(1L);
        return event;
    }
}
