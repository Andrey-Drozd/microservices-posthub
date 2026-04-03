package com.posthub.postservice.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "post.endpoints")
@Data
public class PostEndpointsProperties {

    @NotBlank
    private String posts;

    @NotBlank
    private String id;

    @NotBlank
    private String create;

    @NotBlank
    private String all;

    @NotBlank
    private String search;

    @NotBlank
    private String my;

    @NotBlank
    private String mySearch;
}
