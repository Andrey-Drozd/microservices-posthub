package com.posthub.commentservice.model.exception;

public final class NotFoundException extends RuntimeException {
    private NotFoundException() {}

    public NotFoundException(String message) {
        super(message);
    }
}
