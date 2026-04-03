package com.post_hub.audit_service.security.filter;

import com.post_hub.audit_service.security.model.AuthenticationConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
public class TrustedHeaderAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId = request.getHeader(AuthenticationConstants.X_USER_ID_HEADER);
        String email = request.getHeader(AuthenticationConstants.X_USER_EMAIL_HEADER);
        String rolesRaw = request.getHeader(AuthenticationConstants.X_USER_ROLES_HEADER);

        if (isBlank(userId) && isBlank(email) && isBlank(rolesRaw)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            List<SimpleGrantedAuthority> authorities = parseAuthorities(rolesRaw);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            isBlank(email) ? "gateway-user" : email,
                            null,
                            authorities
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

        } catch (IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            log.debug(
                    "Skip trusted-header auth due to invalid header format: {}",
                    ex.getMessage()
            );
        }

        filterChain.doFilter(request, response);
    }

    private static List<SimpleGrantedAuthority> parseAuthorities(String rolesRaw) {
        if (isBlank(rolesRaw)) {
            return List.of();
        }

        return Arrays.stream(rolesRaw.split(","))
                .map(String::trim)
                .filter(role -> !role.isBlank())
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
