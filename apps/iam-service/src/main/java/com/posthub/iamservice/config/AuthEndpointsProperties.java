package com.posthub.iamservice.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "auth.endpoints")
@Data
public class AuthEndpointsProperties {

    @NotBlank
    private String auth;

    @NotBlank
    private String login;

    @NotBlank
    private String refresh;

    @NotBlank
    private String registration;
}
