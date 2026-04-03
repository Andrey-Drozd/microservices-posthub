package com.posthub.gatewayservice.config;

import com.posthub.gatewayservice.security.BearerTokenAuthenticationConverter;
import com.posthub.gatewayservice.security.JwtReactiveAuthenticationManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.authentication.ServerAuthenticationFailureHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtReactiveAuthenticationManager authenticationManager;

    private static final List<String> PUBLIC_PATH_PATTERNS = List.of(
                    "/actuator/health/**",
                    "/actuator/info",

                    "/*/actuator/health/**",
                    "/*/actuator/info",

                    "/*/v3/**",
                    "/*/swagger-ui/**",
                    "/*/swagger-ui.html",
                    "/*/webjars/**",

                    "/v3/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/webjars/**"
            );

    private static final List<PathPattern> PUBLIC_PATHS = compilePublicPaths(PUBLIC_PATH_PATTERNS);

    private static final List<String> PUBLIC_IAM_AUTH_POST_PATHS = List.of(
            "/iam/auth/login",
            "/iam/auth/refreshToken",
            "/iam/auth/registration"
    );

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        AuthenticationWebFilter jwtAuthWebFilter = new AuthenticationWebFilter(authenticationManager);
        jwtAuthWebFilter.setServerAuthenticationConverter(new BearerTokenAuthenticationConverter());
        jwtAuthWebFilter.setSecurityContextRepository(NoOpServerSecurityContextRepository.getInstance());
        jwtAuthWebFilter.setAuthenticationFailureHandler(unauthorizedFailureHandler());
        jwtAuthWebFilter.setRequiresAuthenticationMatcher(jwtRequiredMatcher());

        return http
                .cors(Customizer.withDefaults())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(PUBLIC_PATH_PATTERNS.toArray(String[]::new)).permitAll()
                        .pathMatchers(HttpMethod.POST, PUBLIC_IAM_AUTH_POST_PATHS.toArray(String[]::new)).permitAll()
                        .anyExchange().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            return exchange.getResponse().setComplete();
                        })
                        .accessDeniedHandler((exchange, e) -> {
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            return exchange.getResponse().setComplete();
                        })
                )
                .addFilterAt(jwtAuthWebFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }

    private static ServerAuthenticationFailureHandler unauthorizedFailureHandler() {
        return (webFilterExchange, exception) -> {
            webFilterExchange.getExchange().getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return webFilterExchange.getExchange().getResponse().setComplete();
        };
    }

    private static ServerWebExchangeMatcher jwtRequiredMatcher() {
        return exchange -> {
            String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (auth == null || auth.isBlank() || !auth.startsWith("Bearer ")) {
                return MatchResult.notMatch();
            }

            if (isPublicEndpoint(exchange)) {
                return MatchResult.notMatch();
            }

            return MatchResult.match();
        };
    }

    private static boolean isPublicEndpoint(org.springframework.web.server.ServerWebExchange exchange) {
        HttpMethod method = exchange.getRequest().getMethod();
        String path = exchange.getRequest().getPath().value();

        if (HttpMethod.OPTIONS.equals(method)) {
            return true;
        }

        if (HttpMethod.POST.equals(method) && PUBLIC_IAM_AUTH_POST_PATHS.contains(path)) {
            return true;
        }

        PathContainer container = PathContainer.parsePath(path);
        for (PathPattern pattern : PUBLIC_PATHS) {
            if (pattern.matches(container)) {
                return true;
            }
        }

        return false;
    }

    private static List<PathPattern> compilePublicPaths(List<String> patterns) {
        PathPatternParser parser = new PathPatternParser();
        return patterns.stream()
                .map(parser::parse)
                .toList();
    }
}
