package com.krev.finances.infrastructure.adapter.out.kafka;

import com.krev.finances.application.port.out.MovementConfirmationPublisher;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementConfirmationOutboxEntity;
import com.krev.finances.infrastructure.adapter.out.persistence.MovementConfirmationOutboxJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class MovementConfirmationOutboxProcessor {
    private static final Logger logger = LoggerFactory.getLogger(MovementConfirmationOutboxProcessor.class);

    private final MovementConfirmationOutboxJpaRepository outboxRepository;
    private final MovementConfirmationPublisher publisher;

    public MovementConfirmationOutboxProcessor(
            MovementConfirmationOutboxJpaRepository outboxRepository,
            MovementConfirmationPublisher publisher
    ) {
        this.outboxRepository = outboxRepository;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${finances.outbox.poll-interval-ms:5000}")
    public void publishPendingEvents() {
        List<MovementConfirmationOutboxEntity> pendingEvents =
                outboxRepository.findTop100ByPublishedAtIsNullOrderByIdAsc();

        for (MovementConfirmationOutboxEntity outboxEvent : pendingEvents) {
            try {
                publisher.publish(outboxEvent.toEvent(), outboxEvent.getMovementId());
                outboxEvent.setPublishedAt(LocalDateTime.now());
                outboxRepository.save(outboxEvent);
            } catch (RuntimeException exception) {
                logger.warn(
                        "Could not publish movement confirmation outbox record {}",
                        outboxEvent.getId(),
                        exception
                );
            }
        }
    }
}
