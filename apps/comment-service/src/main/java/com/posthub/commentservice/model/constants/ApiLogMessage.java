package com.posthub.commentservice.model.constants;

public enum ApiLogMessage {
    POST_INFO_BY_ID("[API][LOGGER] Receiving post with ID: {}"),
    NAME_OF_CURRENT_METHOD("[API][LOGGER] Current method: {}");

    private final String value;

    ApiLogMessage(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
