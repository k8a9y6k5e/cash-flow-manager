package com.krev.auth.application.exceptions;

import java.io.Serial;

public class InvalidRefreshTokenException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public InvalidRefreshTokenException() {
        super("Invalid refresh token");
    }

    public InvalidRefreshTokenException(Throwable cause) {
        super("Invalid refresh token", cause);
    }
}
