package com.example.psa.exception;

/**
 * A request the user can fix, with a message written for them (400).
 * Use this instead of IllegalArgumentException: that one is also thrown by Spring, the JDK and
 * Hibernate with internal details, so its message is never sent to the client.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
