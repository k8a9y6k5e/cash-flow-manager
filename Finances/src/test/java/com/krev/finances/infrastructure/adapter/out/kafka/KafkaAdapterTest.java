package com.krev.finances.infrastructure.adapter.out.kafka;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaAdapterTest {
    @Mock
    private KafkaTemplate<String, MovementConfirmatedRequestedEvent> kafkaTemplate;

    @InjectMocks
    private KafkaAdapter adapter;

    @Test
    void publishesConfirmationUsingTopicAndMovementIdAsKey() {
        MovementConfirmatedRequestedEvent event = new MovementConfirmatedRequestedEvent(
                "EXPENSE",
                80L,
                1L
        );

        CompletableFuture<SendResult<String, MovementConfirmatedRequestedEvent>> future = new CompletableFuture<>();
        future.complete(null);

        when(kafkaTemplate.send("movement.confirmation", "1", event)).thenReturn(future);

        adapter.publish(event, "1");

        verify(kafkaTemplate).send("movement.confirmation", "1", event);
    }

    @Test
    void reportsPublishFailure() {
        MovementConfirmatedRequestedEvent event = new MovementConfirmatedRequestedEvent(
                "INCOME",
                80L,
                1L
        );

        IllegalStateException cause = new IllegalStateException("broker unavailable");

        CompletableFuture<SendResult<String, MovementConfirmatedRequestedEvent>> future = new CompletableFuture<>();
        future.completeExceptionally(cause);

        when(kafkaTemplate.send("movement.confirmation", "1", event)).thenReturn(future);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> adapter.publish(event, "1")
        );

        assertEquals("Could not publish movement confirmation for movement 1", exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}
