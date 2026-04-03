package com.posthub.gatewayservice.filter;

import com.posthub.gatewayservice.security.JwtPrincipal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class UserContextHeadersGlobalFilterTest {

    private final UserContextHeadersGlobalFilter filter = new UserContextHeadersGlobalFilter();

    UserContextHeadersGlobalFilterTest() {
        ReflectionTestUtils.setField(filter, "internalHeaderName", "X-Gateway-Auth");
        ReflectionTestUtils.setField(filter, "internalHeaderValue", "posthub-gateway-internal-local-key");
    }

    @Test
    @DisplayName("Anonymous requests lose spoofed user headers and get the gateway marker")
    void shouldRemoveSpoofedHeadersWhenPrincipalIsAbsent() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/post/posts/all")
                .header("X-User-Id", "999")
                .header("X-User-Email", "hacker@evil.com")
                .header("X-User-Username", "hacker")
                .header("X-User-Roles", "SUPER_ADMIN")
                .header("X-Gateway-Auth", "spoofed")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> mutatedExchangeRef = new AtomicReference<>();
        GatewayFilterChain chain = mutatedExchange -> {
            mutatedExchangeRef.set(mutatedExchange);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        ServerWebExchange mutatedExchange = mutatedExchangeRef.get();
        assertThat(mutatedExchange).isNotNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Id")).isNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Email")).isNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Username")).isNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Roles")).isNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-Gateway-Auth"))
                .isEqualTo("posthub-gateway-internal-local-key");
    }

    @Test
    @DisplayName("Authenticated requests overwrite spoofed headers with trusted JWT data")
    void shouldOverwriteSpoofedHeadersWithJwtPrincipalData() throws Exception {
        MockServerHttpRequest request = MockServerHttpRequest.get("/post/posts/all")
                .header("X-User-Id", "999")
                .header("X-User-Email", "hacker@evil.com")
                .header("X-User-Username", "hacker")
                .header("X-User-Roles", "SUPER_ADMIN")
                .header("X-Gateway-Auth", "spoofed")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                new JwtPrincipal(42, "john@posthub.com", "john"),
                "token",
                List.of(
                        new SimpleGrantedAuthority("USER"),
                        new SimpleGrantedAuthority("EDITOR")
                )
        );

        Method mutateExchangeMethod = UserContextHeadersGlobalFilter.class
                .getDeclaredMethod(
                        "mutateExchange",
                        ServerWebExchange.class,
                        Authentication.class,
                        String.class,
                        String.class
                );
        mutateExchangeMethod.setAccessible(true);

        ServerWebExchange mutatedExchange = (ServerWebExchange) mutateExchangeMethod.invoke(
                null,
                exchange,
                authentication,
                "X-Gateway-Auth",
                "posthub-gateway-internal-local-key"
        );

        assertThat(mutatedExchange).isNotNull();
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("42");
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Email")).isEqualTo("john@posthub.com");
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Username")).isEqualTo("john");
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-User-Roles")).isEqualTo("USER,EDITOR");
        assertThat(mutatedExchange.getRequest().getHeaders().getFirst("X-Gateway-Auth"))
                .isEqualTo("posthub-gateway-internal-local-key");
    }
}
