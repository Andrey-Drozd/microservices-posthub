package com.posthub.postservice.integration.iam;

import com.posthub.postservice.model.constants.AuthenticationConstants;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.security.JwtPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Component
public class IamServiceClient {

    private final RestClient restClient;
    private final String internalHeaderName;
    private final String internalHeaderValue;

    public IamServiceClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder restClientBuilder,
            @Value("${iam.service-id:iam-service}") String iamServiceId,
            @Value("${security.gateway.internal-header-name:" + AuthenticationConstants.GATEWAY_INTERNAL_HEADER + "}")
            String internalHeaderName,
            @Value("${security.gateway.internal-header-value}")
            String internalHeaderValue
    ) {
        this.restClient = restClientBuilder
                .baseUrl("http://" + iamServiceId)
                .build();
        this.internalHeaderName = internalHeaderName;
        this.internalHeaderValue = internalHeaderValue;
    }

    public Optional<String> getUsernameById(Integer userId) {
        try {
            IamResponse<IamUserDTO> response = restClient.get()
                    .uri("/users/public/{id}", userId)
                    .headers(this::propagateTrustedUserHeaders)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            return Optional.ofNullable(response)
                    .map(IamResponse::getPayload)
                    .map(IamUserDTO::username);

        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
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
                    .collect(Collectors.toList());

            if (!authorities.isEmpty()) {
                headers.set(AuthenticationConstants.X_USER_ROLES_HEADER, String.join(",", authorities));
            }
        }

        headers.set(internalHeaderName, internalHeaderValue);
    }
}
