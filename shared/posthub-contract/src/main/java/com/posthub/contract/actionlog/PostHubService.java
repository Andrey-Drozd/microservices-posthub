package com.posthub.contract.actionlog;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

@Getter
@AllArgsConstructor
public enum PostHubService {
    IAM_SERVICE("iam-service"),
    POST_SERVICE("post-service"),
    COMMENT_SERVICE("comment-service"),
    UNDEFINED_SERVICE("undefined-service");

    private final String value;

    @JsonValue
    public String toJson() {
        return value;
    }

    @JsonCreator
    public static PostHubService fromJson(String searchValue) {
        return fromValue(searchValue);
    }

    public static PostHubService fromValue(String searchValue) {
        if (Objects.isNull(searchValue)) {
            return UNDEFINED_SERVICE;
        }

        return Arrays.stream(PostHubService.values())
                .filter(v -> Objects.equals(v.value, searchValue))
                .findFirst()
                .orElse(UNDEFINED_SERVICE);
    }
}
