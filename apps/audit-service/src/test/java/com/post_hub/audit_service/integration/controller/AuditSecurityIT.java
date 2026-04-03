package com.post_hub.audit_service.integration.controller;

import com.post_hub.audit_service.security.model.AuthenticationConstants;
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
class AuditSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /actionLogs/all: без X-User-* headers -> 401")
    void getAllActionLogsWithoutTrustedHeadersReturns401() throws Exception {
        mockMvc.perform(get("/actionLogs/all"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /actionLogs/all: роль USER -> 403")
    void getAllActionLogsAsUserReturns403() throws Exception {
        mockMvc.perform(authenticatedAs(get("/actionLogs/all"), 101, "user@test.com", "USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /actionLogs/all: роль SUPER_ADMIN -> 200")
    void getAllActionLogsAsSuperAdminReturns200() throws Exception {
        mockMvc.perform(authenticatedAs(get("/actionLogs/all"), 201, "admin@test.com", "SUPER_ADMIN"))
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
