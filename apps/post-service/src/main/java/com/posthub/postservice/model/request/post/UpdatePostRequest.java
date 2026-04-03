package com.posthub.postservice.model.request.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

@Data
public class UpdatePostRequest implements Serializable {
    @NotBlank(message = "Title cannot be empty")
    private String title;

    @NotBlank(message = "Content cannot be empty")
    private String content;

    @NotNull(message = "Specify the number of likes")
    private Integer likes;

    public UpdatePostRequest() {}

    public UpdatePostRequest(String title, String content, Integer likes ) {
        this.title = title;
        this.content = content;
        this.likes = likes;
    }
}
