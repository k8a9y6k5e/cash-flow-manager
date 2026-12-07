package com.krev.finances.application.exceptions;

import java.io.Serial;

public class InvalidMovementPeriodException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public InvalidMovementPeriodException(String message) {
        super(message);
    }

    public InvalidMovementPeriodException(String message, Throwable cause) {
        super(message, cause);
    }
}
