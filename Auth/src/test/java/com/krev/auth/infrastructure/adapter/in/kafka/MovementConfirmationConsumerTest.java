package com.krev.auth.infrastructure.adapter.in.kafka;

import com.krev.auth.application.event.MovementConfirmatedRequestedEvent;
import com.krev.auth.application.port.in.UpdateUserBalanceUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MovementConfirmationConsumerTest {

    @Mock
    UpdateUserBalanceUseCase useCase;

    @InjectMocks
    MovementConfirmationConsumer consumer;

    @Test
    void forwardsKafkaEventAndKeyToUseCase() {
        consumer.receive(
                new MovementConfirmatedRequestedEvent("EXPENSE", 45L, 1L),
                "movement-1"
        );

        verify(useCase).execute("movement-1", "EXPENSE", 45L, 1L);
    }
}