package com.krev.auth.application.port.out;

public interface ProcessedMovementRepository {
    boolean exists(Long movementId);

    void markProcessed(Long movementId);
}
