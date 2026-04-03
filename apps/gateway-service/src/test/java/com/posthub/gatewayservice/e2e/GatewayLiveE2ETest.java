package com.posthub.gatewayservice.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.io.IOException;
import java.net.URI;
import java.net.ConnectException;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "gateway.e2e", matches = "true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GatewayLiveE2ETest {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String GATEWAY_URL = System.getProperty("gateway.url", "http://localhost:8100");
    private static final String IAM_URL = System.getProperty("iam.url", "http://localhost:8179");
    private static final String POST_URL = System.getProperty("post.url", "http://localhost:8182");
    private static final String COMMENT_URL = System.getProperty("comment.url", "http://localhost:8183");
    private static final String AUDIT_URL = System.getProperty("audit.url", "http://localhost:8185");
    private static final String JWT_SECRET_BASE64 = System.getProperty("gateway.e2e.jwt.secret", "");

    private static final String TEST_SUFFIX = String.valueOf(System.currentTimeMillis());
    private static final String TEST_EMAIL = "gateway-e2e-" + TEST_SUFFIX + "@posthub.com";
    private static final String TEST_USERNAME = "gatewaye2e" + TEST_SUFFIX;
    private static final String TEST_PASSWORD = "Test123!@#";
    private static final String[] LOGIN_TOKEN_PATHS = {"payload.token", "payload.accessToken"};
    private static final String[] REFRESH_TOKEN_PATHS = {"payload.refreshToken"};
    private static final String[] USER_ID_PATHS = {"payload.id", "payload.userId", "payload.user.id"};
    private static final String[] POST_ID_PATHS = {"payload.id", "payload.postId"};
    private static final String[] COMMENT_ID_PATHS = {"payload.id", "payload.commentId"};

    private static String jwtToken;
    private static String refreshToken;
    private static String userId;
    private static String postId;
    private static String commentId;
    private static final List<String> createdPostIds = new ArrayList<>();
    private static boolean infrastructureReady;
    private static boolean authFlowReady;
    private static boolean postFlowReady;

    @Test
    @Order(1)
    @DisplayName("Preflight: gateway is healthy and reachable on the published entrypoint")
    void preflightShouldVerifyGatewayHealth() throws Exception {
        assertStatusIn(send("GET", GATEWAY_URL + "/actuator/health"), 200);
        infrastructureReady = true;
    }

    @Test
    @Order(2)
    @DisplayName("Perimeter: downstream services are not publicly reachable from the host")
    void perimeterShouldKeepDownstreamServicesUnavailableFromTheHost() throws Exception {
        requireInfrastructureReady();

        assertUnreachableOrStatus("GET", IAM_URL + "/actuator/health", Map.of(), null, 401, 403);
        assertUnreachableOrStatus("GET", POST_URL + "/actuator/health", Map.of(), null, 401, 403);
        assertUnreachableOrStatus("GET", COMMENT_URL + "/actuator/health", Map.of(), null, 401, 403);
        assertUnreachableOrStatus("GET", AUDIT_URL + "/actuator/health", Map.of(), null, 401, 403);

        assertUnreachableOrStatus(
                "GET",
                POST_URL + "/posts/all",
                Map.of(
                        "X-Gateway-Auth", "fake-value",
                        "X-User-Id", "999",
                        "X-User-Email", "hacker@evil.com",
                        "X-User-Roles", "SUPER_ADMIN"
                ),
                null,
                401,
                403
        );
    }

    @Test
    @Order(3)
    @DisplayName("Gateway infrastructure: health, correlation id, CORS, and Swagger routing all work")
    void gatewayInfrastructureShouldExposeHealthCorsAndUnifiedSwagger() throws Exception {
        requireInfrastructureReady();

        HttpResponse<String> gatewayHealth = send("GET", GATEWAY_URL + "/actuator/health");
        assertStatusIn(gatewayHealth, 200);
        assertTrue(header(gatewayHealth.headers(), "X-Correlation-Id").isPresent(), "X-Correlation-Id must be present");

        HttpResponse<String> correlationEcho = send(
                "GET",
                GATEWAY_URL + "/actuator/health",
                Map.of("X-Correlation-Id", "test-correlation-123"),
                null
        );
        assertStatusIn(correlationEcho, 200);
        assertEquals("test-correlation-123", header(correlationEcho.headers(), "X-Correlation-Id").orElse(null));

        HttpResponse<String> protectedWithoutToken = send("GET", GATEWAY_URL + "/post/posts/all");
        assertStatusIn(protectedWithoutToken, 401);

        HttpResponse<String> corsPreflight = send(
                "OPTIONS",
                GATEWAY_URL + "/iam/auth/login",
                Map.of(
                        "Origin", "http://localhost:5173",
                        "Access-Control-Request-Method", "POST",
                        "Access-Control-Request-Headers", "Content-Type,Authorization"
                ),
                null
        );
        assertStatusIn(corsPreflight, 200, 204);
        assertTrue(header(corsPreflight.headers(), "Access-Control-Allow-Origin").isPresent(),
                "Access-Control-Allow-Origin must be present");

        assertStatusIn(send("GET", GATEWAY_URL + "/iam/v3/api-docs"), 200);
        assertStatusIn(send("GET", GATEWAY_URL + "/post/swagger-ui/index.html"), 200, 302);

        HttpResponse<String> unifiedSwaggerUi = send("GET", GATEWAY_URL + "/swagger-ui/index.html");
        assertStatusIn(unifiedSwaggerUi, 200);

        HttpResponse<String> swaggerConfig = send("GET", GATEWAY_URL + "/v3/api-docs/swagger-config");
        assertStatusIn(swaggerConfig, 200);
        String swaggerConfigBody = swaggerConfig.body();
        assertTrue(swaggerConfigBody.contains("/iam/v3/api-docs"), "Swagger config must contain IAM docs");
        assertTrue(swaggerConfigBody.contains("/post/v3/api-docs"), "Swagger config must contain Post docs");
        assertTrue(swaggerConfigBody.contains("/comment/v3/api-docs"), "Swagger config must contain Comment docs");
        assertTrue(swaggerConfigBody.contains("/audit/v3/api-docs"), "Swagger config must contain Audit docs");
    }

    @Test
    @Order(4)
    @DisplayName("IAM auth flow: registration, login, refresh, and invalid credential checks")
    void iamAuthFlowShouldSupportRegistrationLoginRefreshAndRejectInvalidCredentials() throws Exception {
        requireInfrastructureReady();

        HttpResponse<String> registration = send(
                "POST",
                GATEWAY_URL + "/iam/auth/registration",
                jsonHeaders(),
                """
                        {
                          "username":"%s",
                          "email":"%s",
                          "password":"%s",
                          "confirmPassword":"%s"
                        }
                        """.formatted(TEST_USERNAME, TEST_EMAIL, TEST_PASSWORD, TEST_PASSWORD)
        );
        assertStatusIn(registration, 200);

        HttpResponse<String> login = send(
                "POST",
                GATEWAY_URL + "/iam/auth/login",
                jsonHeaders(),
                """
                        {
                          "email":"%s",
                          "password":"%s"
                        }
                        """.formatted(TEST_EMAIL, TEST_PASSWORD)
        );
        assertStatusIn(login, 200);

        JsonNode loginJson = json(login.body());
        assertPathExists(loginJson, "payload", "Login response must contain payload");
        jwtToken = firstNonBlank(loginJson, LOGIN_TOKEN_PATHS);
        refreshToken = firstNonBlank(loginJson, REFRESH_TOKEN_PATHS);
        userId = firstNonBlank(loginJson, USER_ID_PATHS);

        assertNotBlank(jwtToken, "payload.token is required");
        assertNotBlank(refreshToken, "payload.refreshToken is required");
        assertNotBlank(userId, "payload.id/userId is required");

        HttpResponse<String> invalidCredentials = send(
                "POST",
                GATEWAY_URL + "/iam/auth/login",
                jsonHeaders(),
                """
                        {
                          "email":"%s",
                          "password":"WrongPassword"
                        }
                        """.formatted(TEST_EMAIL)
        );
        assertStatusIn(invalidCredentials, 401);

        HttpResponse<String> invalidJwt = send(
                "GET",
                GATEWAY_URL + "/iam/users/private/" + userId,
                Map.of("Authorization", "Bearer invalid.jwt.token"),
                null
        );
        assertStatusIn(invalidJwt, 401);

        HttpResponse<String> refresh = send(
                "POST",
                GATEWAY_URL + "/iam/auth/refreshToken",
                jsonHeaders(),
                """
                        {
                          "refreshToken":"%s"
                        }
                        """.formatted(refreshToken)
        );
        assertStatusIn(refresh, 200);

        HttpResponse<String> privateProfile = send(
                "GET",
                GATEWAY_URL + "/iam/users/private/" + userId,
                authHeaders(),
                null
        );
        assertStatusIn(privateProfile, 200, 403);
        authFlowReady = true;
    }

    @Test
    @Order(5)
    @DisplayName("Post flow: create, read, update, search, and unauthorized create checks")
    void postFlowShouldSupportCrudSearchAndRejectCreateWithoutJwt() throws Exception {
        requireAuthFlowReady();

        HttpResponse<String> createPost = send(
                "POST",
                GATEWAY_URL + "/post/posts/create",
                authJsonHeaders(),
                """
                        {
                          "title":"Gateway e2e post %s",
                          "content":"Created through gateway e2e tests",
                          "likes":0
                        }
                        """.formatted(UUID.randomUUID())
        );
        assertStatusIn(createPost, 200);

        JsonNode createPostJson = json(createPost.body());
        assertPathExists(createPostJson, "payload", "Create post response must contain payload");
        postId = firstNonBlank(createPostJson, POST_ID_PATHS);
        assertNotBlank(postId, "Created post id is required");
        rememberCreatedPost(postId);

        assertStatusIn(send("GET", GATEWAY_URL + "/post/posts/all", authHeaders(), null), 200);
        assertStatusIn(send("GET", GATEWAY_URL + "/post/posts/" + postId, authHeaders(), null), 200);

        HttpResponse<String> updatePost = send(
                "PUT",
                GATEWAY_URL + "/post/posts/" + postId,
                authJsonHeaders(),
                """
                        {
                          "title":"Updated gateway e2e title %s",
                          "content":"Updated content",
                          "likes":0
                        }
                        """.formatted(UUID.randomUUID())
        );
        assertStatusIn(updatePost, 200, 403);

        HttpResponse<String> searchPosts = send(
                "POST",
                GATEWAY_URL + "/post/posts/search?page=0&limit=10",
                authJsonHeaders(),
                """
                        {
                          "keyword":"Gateway"
                        }
                        """
        );
        assertStatusIn(searchPosts, 200);
        assertPathExists(json(searchPosts.body()), "payload", "Search posts response must contain payload");

        HttpResponse<String> createWithoutJwt = send(
                "POST",
                GATEWAY_URL + "/post/posts/create",
                jsonHeaders(),
                """
                        {
                          "title":"Unauthorized",
                          "content":"Should fail",
                          "likes":0
                        }
                        """
        );
        assertStatusIn(createWithoutJwt, 401);
        postFlowReady = true;
    }

    @Test
    @Order(6)
    @DisplayName("Comment flow: create, list, read, and unauthorized create checks")
    void commentFlowShouldSupportCreateListReadAndRejectCreateWithoutJwt() throws Exception {
        requirePostFlowReady();

        assertNotBlank(postId, "Post id must be created before comment tests");

        HttpResponse<String> createComment = send(
                "POST",
                GATEWAY_URL + "/comment/comments/create",
                authJsonHeaders(),
                """
                        {
                          "postId":%s,
                          "message":"Test comment via gateway e2e"
                        }
                        """.formatted(postId)
        );
        assertStatusIn(createComment, 200);

        JsonNode createCommentJson = json(createComment.body());
        assertPathExists(createCommentJson, "payload", "Create comment response must contain payload");
        commentId = firstNonBlank(createCommentJson, COMMENT_ID_PATHS);
        assertNotBlank(commentId, "Created comment id is required");

        assertStatusIn(send("GET", GATEWAY_URL + "/comment/comments/post/" + postId, authHeaders(), null), 200);
        assertStatusIn(send("GET", GATEWAY_URL + "/comment/comments/" + commentId, authHeaders(), null), 200);

        HttpResponse<String> commentWithoutJwt = send(
                "POST",
                GATEWAY_URL + "/comment/comments/create",
                jsonHeaders(),
                """
                        {
                          "postId":%s,
                          "message":"Unauthorized"
                        }
                        """.formatted(postId)
        );
        assertStatusIn(commentWithoutJwt, 401);
    }

    @Test
    @Order(7)
    @DisplayName("Trusted headers: gateway rewrites spoofed user context and rejects unauthenticated spoofing")
    void trustedHeaderPropagationShouldRewriteSpoofedContextAndRejectAnonymousSpoofing() throws Exception {
        requirePostFlowReady();

        assertNotBlank(postId, "Post id must be created before inter-service propagation test");

        HttpResponse<String> withJwtAndSpoofedHeaders = send(
                "GET",
                GATEWAY_URL + "/comment/comments/post/" + postId,
                authHeadersWithSpoofedUserContext(),
                null
        );
        assertStatusIn(withJwtAndSpoofedHeaders, 200);
        assertPathExists(json(withJwtAndSpoofedHeaders.body()), "payload",
                "Inter-service response must contain payload");

        HttpResponse<String> spoofedHeadersWithoutJwt = send(
                "GET",
                GATEWAY_URL + "/comment/comments/post/" + postId,
                Map.of(
                        "X-User-Id", "999",
                        "X-User-Email", "hacker@evil.com",
                        "X-User-Roles", "SUPER_ADMIN"
                ),
                null
        );
        assertStatusIn(spoofedHeadersWithoutJwt, 401);
    }

    @Test
    @Order(8)
    @DisplayName("Audit and edge cases: audit access, spoofing, invalid JSON, validation, and XSS-like payloads")
    void auditAndEdgeCasesShouldHandleAccessValidationAndXssLikePayloads() throws Exception {
        requireAuthFlowReady();

        HttpResponse<String> auditAccess = send(
                "GET",
                GATEWAY_URL + "/audit/actionLogs/all",
                authHeaders(),
                null
        );
        assertStatusIn(auditAccess, 200, 403);

        HttpResponse<String> spoofHeadersWithoutJwt = send(
                "GET",
                GATEWAY_URL + "/post/posts/all",
                Map.of(
                        "X-User-Id", "999",
                        "X-User-Email", "hacker@evil.com",
                        "X-User-Roles", "SUPER_ADMIN"
                ),
                null
        );
        assertStatusIn(spoofHeadersWithoutJwt, 401);

        HttpResponse<String> invalidJsonLogin = send(
                "POST",
                GATEWAY_URL + "/iam/auth/login",
                jsonHeaders(),
                "{\"invalid json}"
        );
        assertStatusIn(invalidJsonLogin, 400, 500);

        HttpResponse<String> sqlLikeLogin = send(
                "POST",
                GATEWAY_URL + "/iam/auth/login",
                jsonHeaders(),
                """
                        {
                          "email":"test@test.com OR 1=1--",
                          "password":"anything"
                        }
                        """
        );
        assertStatusIn(sqlLikeLogin, 401);

        HttpResponse<String> validationError = send(
                "POST",
                GATEWAY_URL + "/post/posts/create",
                authJsonHeaders(),
                """
                        {
                          "title":""
                        }
                        """
        );
        assertStatusIn(validationError, 400);

        HttpResponse<String> xssLikeCreate = send(
                "POST",
                GATEWAY_URL + "/post/posts/create",
                authJsonHeaders(),
                """
                        {
                          "title":"<script>alert(1)</script> %s",
                          "content":"Normal content",
                          "likes":0
                        }
                        """.formatted(UUID.randomUUID())
        );
        assertStatusIn(xssLikeCreate, 200);

        String xssPostId = firstNonBlank(json(xssLikeCreate.body()), POST_ID_PATHS);
        assertNotBlank(xssPostId, "XSS-like post id is required");
        rememberCreatedPost(xssPostId);
    }

    @Test
    @Order(9)
    @DisplayName("JWT negatives: oversized, expired, and invalid-signature tokens are rejected")
    void jwtNegativeCasesShouldRejectOversizedExpiredAndInvalidSignatureTokens() throws Exception {
        requireAuthFlowReady();

        HttpResponse<String> veryLongToken = send(
                "GET",
                GATEWAY_URL + "/post/posts/all",
                Map.of("Authorization", "Bearer " + "a".repeat(10_000)),
                null
        );
        assertStatusIn(veryLongToken, 400, 401, 431);

        String expiredToken = buildToken(
                TEST_EMAIL,
                Integer.parseInt(userId),
                TEST_USERNAME,
                List.of("USER"),
                Instant.now().minusSeconds(3600),
                Instant.now().minusSeconds(60),
                JWT_SECRET_BASE64
        );
        HttpResponse<String> expiredJwt = send(
                "GET",
                GATEWAY_URL + "/post/posts/all",
                Map.of("Authorization", "Bearer " + expiredToken),
                null
        );
        assertStatusIn(expiredJwt, 401);

        String invalidSignatureToken = buildToken(
                TEST_EMAIL,
                Integer.parseInt(userId),
                TEST_USERNAME,
                List.of("USER"),
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Base64TestSecret.otherSecret()
        );
        HttpResponse<String> invalidSignatureJwt = send(
                "GET",
                GATEWAY_URL + "/post/posts/all",
                Map.of("Authorization", "Bearer " + invalidSignatureToken),
                null
        );
        assertStatusIn(invalidSignatureJwt, 401);
    }

    @Test
    @Order(10)
    @DisplayName("Cleanup removes the primary created post after the happy path")
    void cleanupShouldDeleteThePrimaryCreatedPost() throws Exception {
        requirePostFlowReady();

        assertNotBlank(postId, "Post id must be present for cleanup");
        HttpResponse<String> deletePost = send(
                "DELETE",
                GATEWAY_URL + "/post/posts/" + postId,
                authHeaders(),
                null
        );
        assertStatusIn(deletePost, 200, 204);
        createdPostIds.remove(postId);
    }

    @AfterAll
    static void cleanupAfterAll() {
        if (jwtToken == null || jwtToken.isBlank()) {
            return;
        }

        Set<String> uniquePostIds = new LinkedHashSet<>(createdPostIds);
        for (String id : uniquePostIds) {
            if (id == null || id.isBlank()) {
                continue;
            }
            try {
                HttpResponse<String> response = send(
                        "DELETE",
                        GATEWAY_URL + "/post/posts/" + id,
                        authHeadersWithoutAssert(),
                        null
                );
                if (response.statusCode() != 200
                        && response.statusCode() != 204
                        && response.statusCode() != 403
                        && response.statusCode() != 404) {
                    System.err.println(
                            "Cleanup warning: method=DELETE, uri=" + GATEWAY_URL + "/post/posts/" + id
                                    + ", status=" + response.statusCode()
                                    + ", body=" + bodyPreview(response.body())
                    );
                }
            } catch (Exception ex) {
                System.err.println("Cleanup warning: method=DELETE, uri=" + GATEWAY_URL + "/post/posts/" + id
                        + ", error=" + ex.getMessage());
            }
        }
    }

    private static HttpResponse<String> send(String method, String url) throws Exception {
        return send(method, url, Map.of(), null);
    }

    private static HttpResponse<String> send(String method, String url, Map<String, String> headers, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20));

        headers.forEach(builder::header);

        HttpRequest.BodyPublisher bodyPublisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);

        HttpRequest request = builder.method(method, bodyPublisher).build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void assertUnreachableOrStatus(
            String method,
            String url,
            Map<String, String> headers,
            String body,
            int... expectedStatus
    ) throws Exception {
        try {
            assertStatusIn(send(method, url, headers, body), expectedStatus);
        } catch (ConnectException ex) {
            return;
        }
    }

    private static void assertStatusIn(HttpResponse<String> response, int... expected) {
        for (int code : expected) {
            if (response.statusCode() == code) {
                return;
            }
        }
        List<Integer> expectedList = new ArrayList<>(expected.length);
        for (int code : expected) {
            expectedList.add(code);
        }
        String requestInfo = response.request().method() + " " + response.uri();
        assertTrue(false, "Unexpected status " + response.statusCode()
                + " for " + requestInfo
                + ". Expected: " + expectedList
                + ". Body: " + bodyPreview(response.body()));
    }

    private static JsonNode json(String body) throws IOException {
        return OBJECT_MAPPER.readTree(body);
    }

    private static String firstNonBlank(JsonNode root, String... paths) {
        for (String path : paths) {
            String value = textAt(root, path);
            if (value != null && !value.isBlank() && !"null".equalsIgnoreCase(value)) {
                return value;
            }
        }
        return null;
    }

    private static String textAt(JsonNode root, String path) {
        String[] segments = path.split("\\.");
        JsonNode current = root;
        for (String segment : segments) {
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            current = current.path(segment);
        }
        if (current == null || current.isMissingNode() || current.isNull()) {
            return null;
        }
        return current.asText();
    }

    private static void assertPathExists(JsonNode root, String path, String message) {
        JsonNode node = root.path(path);
        assertTrue(!node.isMissingNode() && !node.isNull(), message + " (path: " + path + ")");
    }

    private static String bodyPreview(String body) {
        if (body == null) {
            return "<null>";
        }
        return body.length() > 1500 ? body.substring(0, 1500) + "...(truncated)" : body;
    }

    private static Optional<String> header(HttpHeaders headers, String name) {
        return headers.firstValue(name).or(() -> headers.firstValue(name.toLowerCase()));
    }

    private static Map<String, String> authHeaders() {
        assertNotBlank(jwtToken, "JWT token must be initialized");
        return Map.of("Authorization", "Bearer " + jwtToken);
    }

    private static Map<String, String> authHeadersWithoutAssert() {
        return Map.of("Authorization", "Bearer " + jwtToken);
    }

    private static Map<String, String> jsonHeaders() {
        return Map.of("Content-Type", "application/json");
    }

    private static Map<String, String> authJsonHeaders() {
        assertNotBlank(jwtToken, "JWT token must be initialized");
        return Map.of(
                "Authorization", "Bearer " + jwtToken,
                "Content-Type", "application/json"
        );
    }

    private static Map<String, String> authHeadersWithSpoofedUserContext() {
        assertNotBlank(jwtToken, "JWT token must be initialized");
        return Map.of(
                "Authorization", "Bearer " + jwtToken,
                "X-Gateway-Auth", "spoofed-value",
                "X-User-Id", "999",
                "X-User-Email", "hacker@evil.com",
                "X-User-Roles", "SUPER_ADMIN"
        );
    }

    private static void assertNotBlank(String value, String message) {
        assertNotNull(value, message + " (null)");
        assertFalse(value.isBlank(), message + " (blank)");
    }

    private static void rememberCreatedPost(String id) {
        if (id != null && !id.isBlank()) {
            createdPostIds.add(id);
        }
    }

    private static void requireInfrastructureReady() {
        Assumptions.assumeTrue(infrastructureReady, "Infrastructure is not ready. Run preflight first.");
    }

    private static void requireAuthFlowReady() {
        Assumptions.assumeTrue(authFlowReady, "Auth flow did not complete. Check IAM/gateway availability.");
    }

    private static void requirePostFlowReady() {
        Assumptions.assumeTrue(postFlowReady, "Post flow did not complete. Check dependent tests/results.");
    }

    private static String buildToken(
            String email,
            int uid,
            String username,
            List<String> roles,
            Instant issuedAt,
            Instant expiresAt,
            String base64Secret
    ) {
        return Jwts.builder()
                .setSubject(email)
                .claim("userId", uid)
                .claim("username", username)
                .claim("role", roles)
                .setIssuedAt(Date.from(issuedAt))
                .setExpiration(Date.from(expiresAt))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret)), SignatureAlgorithm.HS512)
                .compact();
    }

    private static final class Base64TestSecret {
        private Base64TestSecret() {
        }

        private static String otherSecret() {
            return "vvmK8YoYwYNw93hylk/7f6Ae/4Dj2OL+Kek+MP4kJ8U8bVFhWpqP2bXQ0GJuv2P1cA3XHcLgpl3y9Xa5wABj5Q==";
        }
    }
}
