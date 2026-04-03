package com.posthub.gatewayservice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.cloud.consul.enabled=false",
                "spring.cloud.consul.discovery.enabled=false",
                "spring.cloud.consul.discovery.register=false",
                "security.gateway.internal-header-value=test-gateway-internal-key",
                "GATEWAY_INTERNAL_HEADER_VALUE=test-gateway-internal-key"
        }
)
@AutoConfigureWebTestClient
class GatewaySecurityIntegrationTest {

    private static final String TEST_JWT_SECRET = Base64.getEncoder()
            .encodeToString("gateway-security-integration-test-secret-0123456789".getBytes());

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.secret", () -> TEST_JWT_SECRET);
    }

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("Gateway health is public and always returns a correlation id")
    void gatewayHealthShouldBePublicAndContainCorrelationId() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    @DisplayName("Gateway preserves an incoming correlation id")
    void gatewayShouldPreserveIncomingCorrelationId() {
        webTestClient.get()
                .uri("/actuator/health")
                .header("X-Correlation-Id", "test-correlation-123")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Correlation-Id", "test-correlation-123");
    }

    @Test
    @DisplayName("Public endpoints stay accessible even with an invalid bearer token")
    void publicEndpointShouldNotBeBlockedByInvalidBearerToken() {
        webTestClient.get()
                .uri("/actuator/health")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("Gateway Swagger UI is public")
    void gatewaySwaggerUiShouldBePublic() {
        webTestClient.get()
                .uri("/swagger-ui/index.html")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    @DisplayName("Gateway Swagger config exposes all downstream API docs")
    void gatewaySwaggerConfigShouldContainAllServiceDocs() {
        webTestClient.get()
                .uri("/v3/api-docs/swagger-config")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    assertThat(body).contains("/iam/v3/api-docs");
                    assertThat(body).contains("/post/v3/api-docs");
                    assertThat(body).contains("/comment/v3/api-docs");
                    assertThat(body).contains("/audit/v3/api-docs");
                });
    }

    @Test
    @DisplayName("Protected endpoints return 401 when the token is missing")
    void protectedEndpointShouldReturn401WhenTokenIsMissing() {
        webTestClient.get()
                .uri("/post/posts/all")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Protected endpoints return 401 when the token is invalid")
    void protectedEndpointShouldReturn401WhenTokenIsInvalid() {
        webTestClient.get()
                .uri("/post/posts/all")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Protected endpoints return 401 when the Bearer prefix is missing")
    void protectedEndpointShouldReturn401WhenBearerPrefixIsMissing() {
        webTestClient.get()
                .uri("/post/posts/all")
                .header(HttpHeaders.AUTHORIZATION, "invalid-token-without-bearer")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Spoofed X-User-* headers do not bypass authentication")
    void protectedEndpointShouldReturn401WhenUserHeadersAreSpoofedWithoutToken() {
        webTestClient.get()
                .uri("/post/posts/all")
                .header("X-User-Id", "999")
                .header("X-User-Email", "hacker@evil.com")
                .header("X-User-Username", "hacker")
                .header("X-User-Roles", "SUPER_ADMIN")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("IAM login with a trailing slash is not treated as a public endpoint")
    void iamLoginWithTrailingSlashShouldReturn401() {
        webTestClient.post()
                .uri("/iam/auth/login/")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .bodyValue("""
                        {"email":"user@test.com","password":"password"}
                        """)
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
