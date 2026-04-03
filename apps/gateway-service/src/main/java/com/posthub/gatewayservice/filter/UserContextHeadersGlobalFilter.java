package com.posthub.gatewayservice.filter;

import com.posthub.gatewayservice.model.constants.AuthenticationConstants;
import com.posthub.gatewayservice.security.JwtPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.stream.Collectors;

@Slf4j
@Component
public class UserContextHeadersGlobalFilter implements GlobalFilter, Ordered {

    private static final String X_USER_ID = "X-User-Id";
    private static final String X_USER_EMAIL = "X-User-Email";
    private static final String X_USER_USERNAME = "X-User-Username";
    private static final String X_USER_ROLES = "X-User-Roles";

    @Value("${security.gateway.internal-header-name:" + AuthenticationConstants.GATEWAY_INTERNAL_HEADER + "}")
    private String internalHeaderName = AuthenticationConstants.GATEWAY_INTERNAL_HEADER;

    @Value("${security.gateway.internal-header-value}")
    private String internalHeaderValue;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .ofType(Authentication.class)
                .flatMap(auth -> chain.filter(mutateExchange(exchange, auth, internalHeaderName, internalHeaderValue)))
                .switchIfEmpty(Mono.defer(() -> chain.filter(
                        mutateExchange(exchange, null, internalHeaderName, internalHeaderValue)))
                );
    }

    private static ServerWebExchange mutateExchange(
            ServerWebExchange exchange,
            Authentication auth,
            String internalHeaderName,
            String internalHeaderValue
    ) {
        ServerHttpRequest.Builder requestBuilder = exchange.getRequest()
                .mutate()
                .headers(headers -> {
                    headers.remove(X_USER_ID);
                    headers.remove(X_USER_EMAIL);
                    headers.remove(X_USER_USERNAME);
                    headers.remove(X_USER_ROLES);
                    headers.remove(internalHeaderName);
                });

        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof JwtPrincipal principal) {
            if (principal.userId() != null) {
                requestBuilder.header(X_USER_ID, String.valueOf(principal.userId()));
            }
            if (principal.email() != null && !principal.email().isBlank()) {
                requestBuilder.header(X_USER_EMAIL, principal.email());
            }
            if (principal.username() != null && !principal.username().isBlank()) {
                requestBuilder.header(X_USER_USERNAME, principal.username());
            }

            String roles = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.joining(","));
            if (!roles.isBlank()) {
                requestBuilder.header(X_USER_ROLES, roles);
            }

            if (log.isTraceEnabled()) {
                log.trace("Gateway user-context headers set. userId={}, roles={}", principal.userId(), roles);
            }
        }

        requestBuilder.header(internalHeaderName, internalHeaderValue);

        return exchange.mutate()
                .request(requestBuilder.build())
                .build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
