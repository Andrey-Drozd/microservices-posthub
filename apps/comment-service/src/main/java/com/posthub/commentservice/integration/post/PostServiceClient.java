package com.posthub.commentservice.integration.post;

import com.posthub.commentservice.model.constants.AuthenticationConstants;
import com.posthub.commentservice.security.JwtPrincipal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class PostServiceClient {

    private final RestClient restClient;
    private final String internalHeaderName;
    private final String internalHeaderValue;

    public PostServiceClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder restClientBuilder,
            @Value("${post.service-id:post-service}") String postServiceId,
            @Value("${security.gateway.internal-header-name:" + AuthenticationConstants.GATEWAY_INTERNAL_HEADER + "}")
            String internalHeaderName,
            @Value("${security.gateway.internal-header-value}")
            String internalHeaderValue
    ) {
        this.restClient = restClientBuilder
                .baseUrl("http://" + postServiceId)
                .build();
        this.internalHeaderName = internalHeaderName;
        this.internalHeaderValue = internalHeaderValue;
    }

    public boolean existsById(Integer postId) {
        try {
            restClient.get()
                    .uri("/posts/{id}/exists", postId)
                    .headers(this::propagateTrustedUserHeaders)
                    .retrieve()
                    .toBodilessEntity();

            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }

    private void propagateTrustedUserHeaders(org.springframework.http.HttpHeaders headers) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null) {
            if (auth.getPrincipal() instanceof JwtPrincipal principal) {
                if (principal.userId() != null) {
                    headers.set(AuthenticationConstants.X_USER_ID_HEADER, String.valueOf(principal.userId()));
                }
                if (principal.email() != null && !principal.email().isBlank()) {
                    headers.set(AuthenticationConstants.X_USER_EMAIL_HEADER, principal.email());
                }
            }

            List<String> authorities = auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(role -> role != null && !role.isBlank())
                    .toList();

            if (!authorities.isEmpty()) {
                headers.set(AuthenticationConstants.X_USER_ROLES_HEADER, String.join(",", authorities));
            }
        }

        headers.set(internalHeaderName, internalHeaderValue);
    }
}
