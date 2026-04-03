package com.posthub.gatewayservice.security;

import com.posthub.gatewayservice.model.constants.AuthenticationConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtReactiveAuthenticationManager implements ReactiveAuthenticationManager {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public Mono<Authentication> authenticate(Authentication authentication) {
        Object credentials = authentication == null ? null : authentication.getCredentials();
        if (!(credentials instanceof String token) || token.isBlank()) {
            return Mono.empty();
        }

        try {
            Claims claims = jwtTokenProvider.parseClaims(token);

            Integer userId = extractUserId(claims);
            String email = claims.getSubject();
            String username = claims.get(AuthenticationConstants.USERNAME, String.class);

            List<GrantedAuthority> authorities = extractRoles(claims).stream()
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .map(SimpleGrantedAuthority::new)
                    .map(a -> (GrantedAuthority) a)
                    .toList();

            JwtPrincipal principal = new JwtPrincipal(userId, email, username);

            return Mono.just(new UsernamePasswordAuthenticationToken(principal, token, authorities));

        } catch (JwtException | IllegalArgumentException e) {
            return Mono.error(new BadCredentialsException("Invalid JWT", e));
        }
    }

    private static Integer extractUserId(Claims claims) {
        Object userIdClaim = claims.get(AuthenticationConstants.USER_ID);
        if (!(userIdClaim instanceof Number number)) {
            throw new JwtException("userId claim is missing or has invalid type");
        }
        return number.intValue();
    }

    @SuppressWarnings("unchecked")
    private static List<String> extractRoles(Claims claims) {
        Object roles = claims.get(AuthenticationConstants.ROLE);
        if (roles == null) {
            return List.of();
        }

        if (roles instanceof List<?> list) {
            return list.stream()
                    .map(v -> v == null ? null : String.valueOf(v))
                    .filter(Objects::nonNull)
                    .toList();
        }

        return Optional.of(String.valueOf(roles))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(List::of)
                .orElseGet(List::of);
    }
}
