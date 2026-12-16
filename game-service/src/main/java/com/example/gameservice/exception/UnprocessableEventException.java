package com.example.gameservice.exception;

/** The event can never be processed (unreadable, incomplete or for an unknown game), so retrying is pointless. */
public class UnprocessableEventException extends RuntimeException {

    public UnprocessableEventException(String message) {
        super(message);
    }

    public UnprocessableEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
