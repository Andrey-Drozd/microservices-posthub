package com.posthub.commentservice.integration.controller;

import com.posthub.commentservice.model.constants.AuthenticationConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "security.gateway.edge-only.enabled=false",
        "security.gateway.internal-header-value=test-gateway-internal-key",
        "GATEWAY_INTERNAL_HEADER_VALUE=test-gateway-internal-key"
})
@Transactional
class CommentSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /comments/post/{postId}: без X-User-* headers -> 401")
    void getCommentsByPostWithoutTrustedHeadersReturns401() throws Exception {
        mockMvc.perform(get("/comments/post/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /comments/post/{postId}: невалидный X-User-Id -> 401")
    void getCommentsByPostWithInvalidUserIdHeaderReturns401() throws Exception {
        mockMvc.perform(
                        get("/comments/post/1")
                                .header(AuthenticationConstants.X_USER_ID_HEADER, "NaN")
                                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, "user@test.com")
                                .header(AuthenticationConstants.X_USER_ROLES_HEADER, "USER")
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /comments/post/0: валидные X-User-* headers -> 400 (валидация контроллера)")
    void getCommentsByPostWithTrustedHeadersReachesControllerValidation() throws Exception {
        mockMvc.perform(authenticatedAs(get("/comments/post/0"), 401, "user@test.com", "USER"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /comments/post/{postId}: только email/roles без userId -> 401")
    void getCommentsByPostWithPartialTrustedHeadersReturns401() throws Exception {
        mockMvc.perform(
                        get("/comments/post/1")
                                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, "user@test.com")
                                .header(AuthenticationConstants.X_USER_ROLES_HEADER, "USER")
                )
                .andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder authenticatedAs(
            MockHttpServletRequestBuilder request,
            int userId,
            String email,
            String roles
    ) {
        return request
                .header(AuthenticationConstants.X_USER_ID_HEADER, String.valueOf(userId))
                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, email)
                .header(AuthenticationConstants.X_USER_ROLES_HEADER, roles);
    }
}
