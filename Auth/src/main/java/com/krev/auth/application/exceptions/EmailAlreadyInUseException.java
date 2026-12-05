package com.krev.auth.application.exceptions;

public class EmailAlreadyInUseException extends ApplicationException {
    public EmailAlreadyInUseException(String message) {
        super(message);
    }
}
