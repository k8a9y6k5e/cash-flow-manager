package com.krev.auth.application.exceptions;

public class InvalidMovementIdException extends ApplicationException {
    public InvalidMovementIdException(String message) {
        super(message);
    }

    public InvalidMovementIdException(String message, Throwable cause) {
        super(message, cause);
    }
}
