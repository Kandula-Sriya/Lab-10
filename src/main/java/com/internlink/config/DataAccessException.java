package com.internlink.config;

/** Unchecked wrapper for database failures, carrying a message that is safe to show users. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
