package com.krev.auth.application.exceptions;

public class InvalidExternalIdentityException extends ApplicationException {
    public InvalidExternalIdentityException() {
        super("Google account could not be verified or is linked to another account");
    }
}
