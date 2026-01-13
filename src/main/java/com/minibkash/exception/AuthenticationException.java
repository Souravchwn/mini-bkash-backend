package com.minibkash.exception;

public class AuthenticationException extends BusinessException {
    public AuthenticationException(String message) {
        super("AUTH_FAILED", message);
    }
}
