package com.krev.finances.infrastructure.adapter.out.persistence;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import com.krev.finances.application.port.out.MovementConfirmationOutboxPort;
import org.springframework.stereotype.Repository;

@Repository
public class MovementConfirmationOutboxAdapter implements MovementConfirmationOutboxPort {
    private final MovementConfirmationOutboxJpaRepository repository;

    public MovementConfirmationOutboxAdapter(MovementConfirmationOutboxJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void enqueue(MovementConfirmatedRequestedEvent event, String movementId) {
        repository.save(new MovementConfirmationOutboxEntity(event, movementId));
    }
}
