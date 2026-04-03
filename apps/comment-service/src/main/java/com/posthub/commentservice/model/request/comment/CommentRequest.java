package com.posthub.commentservice.model.request.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

@Data
public class CommentRequest implements Serializable {

    @NotNull(message = "Post ID cannot be null")
    private Integer postId;

    @NotBlank(message = "Content cannot be empty")
    private String message;

    public CommentRequest() {}

    public CommentRequest(Integer postId, String message) {
        this.postId = postId;
        this.message = message;
    }
}
