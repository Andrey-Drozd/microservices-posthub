package com.posthub.iamservice.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "user.endpoints")
@Data
public class UserEndpointsProperties {

    @NotBlank
    private String users;

    @NotBlank
    private String publicId;

    @NotBlank
    private String privateId;

    @NotBlank
    private String publicList;

    @NotBlank
    private String privateAll;

    @NotBlank
    private String privateSearch;
}
