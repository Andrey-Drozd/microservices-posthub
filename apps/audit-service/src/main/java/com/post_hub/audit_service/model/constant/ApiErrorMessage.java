package com.post_hub.audit_service.model.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Locale;

@Getter
@AllArgsConstructor
public enum ApiErrorMessage {
    INVALID_TOKEN_PROVIDED("Invalid token provided"),
    INVALID_EMAIL("Invalid email"),
    USER_ACCESS_DENIED("User %s with tenantId %s doesn't have access to requested tenantId %s resource"),
    NOT_FOUND_ACTION_LOG("LogId: '%s' is not found in DB"),
    NOT_FOUND_LOG_USER("LogId: '%s' for userId: '%s' is not found in DB"),
    EMPTY_USER_ID("User ID must not be null"),
    ACCESS_DENIED("Access denied: You can only view your own logs."),
    ACCESS_THROUGH_NOT_API_SERVICE("Unauthorized Access, you should pass through the API service");

    private final String value;

    public String getMessage(Object... params) {
        return String.format(Locale.ROOT, value, params);
    }
}
