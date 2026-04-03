package com.posthub.commentservice.security.filter;

import com.posthub.commentservice.model.constants.AuthenticationConstants;
import com.posthub.commentservice.security.JwtPrincipal;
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

        String userIdRaw = request.getHeader(AuthenticationConstants.X_USER_ID_HEADER);
        String email = request.getHeader(AuthenticationConstants.X_USER_EMAIL_HEADER);
        String rolesRaw = request.getHeader(AuthenticationConstants.X_USER_ROLES_HEADER);

        if (isBlank(userIdRaw) && isBlank(email) && isBlank(rolesRaw)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Integer userId = parseUserId(userIdRaw);
            if (userId == null || isBlank(email)) {
                filterChain.doFilter(request, response);
                return;
            }

            List<SimpleGrantedAuthority> authorities = parseAuthorities(rolesRaw);
            JwtPrincipal principal = new JwtPrincipal(userId, email);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    authorities
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            log.debug("Skip trusted-header auth due to invalid header format: {}", ex.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private static Integer parseUserId(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        return Integer.valueOf(raw.trim());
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
