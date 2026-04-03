package com.posthub.postservice.integration.controller;

import com.posthub.postservice.model.constants.AuthenticationConstants;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class PostSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /posts/all: без X-User-* headers -> 401")
    void getAllPostsWithoutTrustedHeadersReturns401() throws Exception {
        mockMvc.perform(get("/posts/all"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /posts/all: невалидный X-User-Id -> 401")
    void getAllPostsWithInvalidUserIdHeaderReturns401() throws Exception {
        mockMvc.perform(
                        get("/posts/all")
                                .header(AuthenticationConstants.X_USER_ID_HEADER, "not-a-number")
                                .header(AuthenticationConstants.X_USER_EMAIL_HEADER, "admin@test.com")
                                .header(AuthenticationConstants.X_USER_ROLES_HEADER, "ADMIN")
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("DELETE /posts/{id}: роль USER для чужого поста -> 403")
    void deleteForeignPostAsUserReturns403() throws Exception {
        mockMvc.perform(authenticatedAs(delete("/posts/1"), 101, "user@test.com", "USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /posts/all: роль ADMIN -> 200")
    void getAllPostsAsAdminReturns200() throws Exception {
        mockMvc.perform(authenticatedAs(get("/posts/all"), 201, "admin@test.com", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /posts/my: роль USER -> 200")
    void getMyPostsAsUserReturns200() throws Exception {
        mockMvc.perform(authenticatedAs(get("/posts/my"), 301, "owner@test.com", "USER"))
                .andExpect(status().isOk());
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
