package com.posthub.commentservice.model.constants;

import java.util.Locale;

public enum ApiErrorMessage {
    POST_NOT_FOUND_BY_ID("[API][LOGGER] Post with ID: %s was not found"),
    POST_ALREADY_EXISTS("[API][LOGGER] Post with Title: %s already exists"),

    COMMENT_NOT_FOUND_BY_ID("[API][LOGGER] Comment with ID: %s was not found"),

    USER_NOT_FOUND_BY_ID("[API][LOGGER] User with ID: %s was not found"),
    USER_ALREADY_EXISTS("[API][LOGGER] User: %s already exists"),
    USER_EMAIL_ALREADY_EXISTS("[API][LOGGER] User email: %s already exists"),
    USER_ROLE_NOT_FOUND("[API][LOGGER] Role was not found"),
    EMAIL_NOT_FOUND("[API][LOGGER] Email was not found"),
    ERROR_DURING_JWT_PROCESSING("An unexpected error occurred during JWT processing"),
    TOKEN_EXPIRED("Token expired."),
    UNEXPECTED_ERROR_OCCURRED("An unexpected error occurred. Please try again later."),
    INVALID_TOKEN_SIGNATURE("Invalid token signature"),

    AUTHENTICATION_FAILED_FOR_USER("Authentication failed for user: {}."),
    INVALID_USER_OR_PASSWORD("Invalid email or password. Try again"),
    INVALID_USER_REGISTRATION_STATUS("Invalid user registration status: %s."),
    NOT_FOUND_REFRESH_TOKEN("Refresh token not found."),
    USER_ID_NOT_FOUND_IN_TOKEN("User ID not found in token.");

    private final String message;

    ApiErrorMessage(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public String getMessage(Object... args) {
        return String.format(Locale.ROOT, message, args);
    }
}
