package com.posthub.postservice.model.exception;

public final class NotFoundException extends RuntimeException {
    private NotFoundException() {}

    public NotFoundException(String message) {
        super(message);
    }
}
