package com.post_hub.audit_service.config;

import com.post_hub.audit_service.security.filter.TrustedHeaderAuthenticationFilter;
import com.post_hub.audit_service.security.filter.GatewayTrustFilter;
import com.post_hub.audit_service.security.model.IamServiceUserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String[] NOT_SECURED_URLS_SWAGGER = {
            "/v3/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/webjars/**"
    };

    private static final String[] NOT_SECURED_URLS_ACTUATOR = {
            "/actuator/health/**",
            "/actuator/info"
    };

    private final TrustedHeaderAuthenticationFilter trustedHeaderAuthenticationFilter;
    private final GatewayTrustFilter gatewayTrustFilter;

    @Value("${end_points.actionLogs}")
    private String actionLogsBasePath;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(NOT_SECURED_URLS_SWAGGER).permitAll()
                        .requestMatchers(NOT_SECURED_URLS_ACTUATOR).permitAll()
                        .requestMatchers(actionLogsBasePath + "/**")
                        .hasAuthority(IamServiceUserRole.SUPER_ADMIN.getRole())
                        .anyRequest().denyAll()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                )
                .addFilterBefore(trustedHeaderAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(gatewayTrustFilter, TrustedHeaderAuthenticationFilter.class);
        return http.build();
    }
}
