package com.posthub.commentservice.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "comment.endpoints")
@Data
public class CommentEndpointsProperties {

    @NotBlank
    private String comments;

    @NotBlank
    private String id;

    @NotBlank
    private String create;

    @NotBlank
    private String byPost;
}
