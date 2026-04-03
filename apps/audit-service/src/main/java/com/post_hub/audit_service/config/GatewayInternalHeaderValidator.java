package com.post_hub.audit_service.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class GatewayInternalHeaderValidator {

    private static final String LEGACY_LOCAL_DEFAULT = "posthub-gateway-internal-local-key";

    private final Environment environment;

    @Value("${security.gateway.edge-only.enabled:true}")
    private boolean edgeOnlyEnabled;

    @Value("${security.gateway.internal-header-value:}")
    private String configuredHeaderValue;

    @Value("${GATEWAY_INTERNAL_HEADER_VALUE:}")
    private String envHeaderValue;

    @PostConstruct
    void validate() {
        if (!edgeOnlyEnabled) {
            return;
        }

        boolean localProfile = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> "local".equalsIgnoreCase(profile));

        if (configuredHeaderValue == null || configuredHeaderValue.isBlank()) {
            throw new IllegalStateException(
                    "Missing security.gateway.internal-header-value. " +
                            "Set GATEWAY_INTERNAL_HEADER_VALUE."
            );
        }

        if (!localProfile && LEGACY_LOCAL_DEFAULT.equals(configuredHeaderValue)) {
            throw new IllegalStateException(
                    "Insecure gateway internal header value is forbidden outside local profile."
            );
        }

        if (!envHeaderValue.isBlank() && !configuredHeaderValue.equals(envHeaderValue)) {
            throw new IllegalStateException(
                    "Mismatch between security.gateway.internal-header-value and GATEWAY_INTERNAL_HEADER_VALUE."
            );
        }
    }
}
