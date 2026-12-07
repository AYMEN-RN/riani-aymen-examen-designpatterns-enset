package com.logistique.aspect;

public class SecurityAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SecurityAccessException(String message) {
        super(message);
    }

    public SecurityAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
