package com.posthub.commentservice.model.constants;

public enum ApiMessage {

    TOKEN_CREATED_OR_UPDATED("Users token has been created or updated");

    private final String message;

    ApiMessage(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
