package com.krev.finances.application.exceptions;

import java.io.Serial;

public class NoMovementsFoundException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public NoMovementsFoundException(String message) {
        super(message);
    }
}
