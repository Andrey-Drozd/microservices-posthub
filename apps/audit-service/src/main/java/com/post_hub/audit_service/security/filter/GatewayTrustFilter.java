package com.post_hub.audit_service.security.filter;

import com.post_hub.audit_service.security.model.AuthenticationConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
public class GatewayTrustFilter extends OncePerRequestFilter {

    @Value("${security.gateway.edge-only.enabled:true}")
    private boolean edgeOnlyEnabled;

    @Value("${security.gateway.internal-header-name:" + AuthenticationConstants.GATEWAY_INTERNAL_HEADER + "}")
    private String internalHeaderName;

    @Value("${security.gateway.internal-header-value}")
    private String internalHeaderValue;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!edgeOnlyEnabled || isDirectPathAllowed(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String actualHeaderValue = request.getHeader(internalHeaderName);

        if (internalHeaderValue.equals(actualHeaderValue)) {
            filterChain.doFilter(request, response);
            return;
        }

        log.debug("Reject direct request without valid gateway marker. method={}, uri={}",
                request.getMethod(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"message\":\"Access allowed only via gateway\"}");
    }

    private static boolean isDirectPathAllowed(String uri) {

        if (uri == null) {
            return false;
        }

        return uri.startsWith("/actuator/health")
                || uri.equals("/actuator/info")
                || uri.equals("/error");
    }
}
