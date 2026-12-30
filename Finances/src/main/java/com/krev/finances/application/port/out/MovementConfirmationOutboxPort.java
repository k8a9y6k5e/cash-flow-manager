package com.krev.finances.application.port.out;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;

public interface MovementConfirmationOutboxPort {
    void enqueue(MovementConfirmatedRequestedEvent event, String movementId);
}
