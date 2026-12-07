package com.logistique.model;

/**
 * Exception metier de la couche logistique.
 */
public class LogistiqueException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LogistiqueException(String message) {
        super(message);
    }

    public LogistiqueException(String message, Throwable cause) {
        super(message, cause);
    }
}
