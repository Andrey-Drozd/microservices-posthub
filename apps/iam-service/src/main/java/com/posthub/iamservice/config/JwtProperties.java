package com.posthub.iamservice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "security.jwt")
@Data
public class JwtProperties {
    @NotBlank
    private String secret;

    @NotNull
    @Positive
    private Integer lifetime;

    @NotNull
    @Positive
    private Integer expiration;
}
