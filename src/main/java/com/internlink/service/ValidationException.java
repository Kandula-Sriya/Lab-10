package com.internlink.service;

/** A business rule or input check failed. The message is written for the end user. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
