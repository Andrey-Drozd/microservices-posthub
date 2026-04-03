package com.post_hub.audit_service.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.List;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "PostHub Utils Service API",
                version = "v1",
                description = "Service for reading and managing action logs"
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
    private static final String CONTROLLER_PACKAGE = "com.post_hub.audit_service.controller";
    private static final String ACTUATOR_PATH_PATTERN = "/actuator/**";

    @Value("${swagger.servers.first:}")
    private String firstServer;

    @Value("${swagger.servers.second:}")
    private String secondServer;

    private record ServerCandidate(String url, String description) {}

    @Bean
    public GroupedOpenApi utilsServiceApi(OpenApiCustomizer serverCustomizer) {
        return GroupedOpenApi.builder()
                .group("audit-service")
                .packagesToScan(CONTROLLER_PACKAGE)
                .addOpenApiCustomizer(serverCustomizer)
                .build();
    }

    @Bean
    public GroupedOpenApi actuatorApi(OpenApiCustomizer serverCustomizer) {
        return GroupedOpenApi.builder()
                .group("audit-service-actuator")
                .pathsToMatch(ACTUATOR_PATH_PATTERN)
                .addOpenApiCustomizer(serverCustomizer)
                .build();
    }

    @Bean
    public OpenApiCustomizer serverCustomizer() {
        return openApi -> {
            List<Server> servers = List.of(
                            new ServerCandidate(firstServer, "API Server"),
                            new ServerCandidate(secondServer, "Second API Server")
                    ).stream()
                    .filter(candidate -> StringUtils.hasText(candidate.url()))
                    .map(candidate -> {
                        Server server = new Server();
                        server.setUrl(candidate.url().trim());
                        server.setDescription(candidate.description());
                        return server;
                    })
                    .toList();

            if (!servers.isEmpty()) {
                openApi.setServers(servers);
            }
        };
    }
}
