package com.posthub.commentservice.kafka.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

@Getter
@RequiredArgsConstructor
public enum KafkaLogMessage {
    USER_CREATED("User \"%s\" was created"),
    USER_UPDATED("User \"%s\" updated profile"),
    USER_DELETED("User \"%s\" was deleted"),

    POST_CREATED("Post created by userId: %s, postId: %s"),
    POST_UPDATED("Post updated by userId: %s, postId: %s"),
    POST_DELETED("Post deleted by userId: %s, postId: %s"),

    COMMENT_CREATED("Comment created by userId: %s, commentId: %s");

    private final String template;

    public String format(Object... args) {
        return String.format(Locale.ROOT, template, args);
    }
}
