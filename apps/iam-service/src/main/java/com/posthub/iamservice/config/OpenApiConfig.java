package com.posthub.iamservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableConfigurationProperties(OpenApiConfig.OpenApiProperties.class)
@OpenAPIDefinition(
        info = @Info(
                title = "PostHub IAM Service API",
                version = "v1",
                description = "Identity & Access Management service for PostHub platform"
        )
)
@SecurityScheme(
        name = OpenApiConfig.SECURITY_SCHEME_NAME,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_NAME = "bearerAuth";

    private static final String CONTROLLER_PACKAGE = "com.posthub.iamservice.controller";
    private static final String ACTUATOR_PATH_PATTERN = "/actuator/**";

    private final OpenApiProperties openApiProperties;
    private final String applicationName;

    public OpenApiConfig(
            OpenApiProperties openApiProperties,
            @Value("${spring.application.name:iam-service}") String applicationName
    ) {
        this.openApiProperties = openApiProperties;
        this.applicationName = applicationName;
    }

    @Bean
    public GroupedOpenApi publicApi(OpenApiCustomizer serverCustomizer) {
        return GroupedOpenApi.builder()
                .group(resolveGroupName())
                .packagesToScan(CONTROLLER_PACKAGE)
                .addOpenApiCustomizer(serverCustomizer)
                .build();
    }

    @Bean
    public GroupedOpenApi actuatorApi(OpenApiCustomizer serverCustomizer) {
        return GroupedOpenApi.builder()
                .group(resolveGroupName() + "-actuator")
                .pathsToMatch(ACTUATOR_PATH_PATTERN)
                .addOpenApiCustomizer(serverCustomizer)
                .build();
    }

    @Bean
    public OpenApiCustomizer serverCustomizer() {
        return openApi -> {
            List<OpenApiProperties.ServerProperties> configuredServers =
                    openApiProperties.getServers();

            if (configuredServers.isEmpty()) {
                return;
            }

            List<Server> servers = configuredServers.stream()
                    .filter(s -> StringUtils.hasText(s.getUrl()))
                    .map(s -> {
                        Server server = new Server();
                        server.setUrl(s.getUrl().trim());
                        server.setDescription(s.getDescription());
                        return server;
                    })
                    .toList();

            if (!servers.isEmpty()) {
                openApi.setServers(servers);
            }
        };
    }

    private String resolveGroupName() {
        return StringUtils.hasText(openApiProperties.getGroup())
                ? openApiProperties.getGroup().trim()
                : applicationName;
    }

    @Data
    @Validated
    @ConfigurationProperties(prefix = "app.openapi")
    public static class OpenApiProperties {

        private String group;

        @Valid
        private List<ServerProperties> servers = new ArrayList<>();

        @Data
        public static class ServerProperties {

            @NotBlank
            private String url;

            private String description;
        }
    }
}
