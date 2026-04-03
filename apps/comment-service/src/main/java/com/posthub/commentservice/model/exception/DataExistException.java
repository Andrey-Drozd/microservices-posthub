package com.posthub.commentservice.model.exception;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DataExistException extends RuntimeException {

    public DataExistException(String message) {
        super(message);
    }
}
