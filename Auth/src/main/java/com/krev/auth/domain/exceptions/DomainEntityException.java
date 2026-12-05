package com.krev.auth.domain.exceptions;

public class DomainEntityException extends DomainException {
    public DomainEntityException(String message) {
        super(message);
    }

    public DomainEntityException(String message, Throwable cause) {
        super(message, cause);
    }
}
