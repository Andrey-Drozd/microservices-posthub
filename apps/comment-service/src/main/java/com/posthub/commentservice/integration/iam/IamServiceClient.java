package com.posthub.commentservice.integration.iam;

import com.posthub.commentservice.model.constants.AuthenticationConstants;
import com.posthub.commentservice.model.dto.post.PostOwnerDTO;
import com.posthub.commentservice.model.response.IamResponse;
import com.posthub.commentservice.security.JwtPrincipal;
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
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    public Optional<PostOwnerDTO> getOwnerById(Integer userId) {
        try {
            IamResponse<IamUserDTO> response = restClient.get()
                    .uri("/users/public/{id}", userId)
                    .headers(this::propagateTrustedUserHeaders)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            IamUserDTO user = response == null ? null : response.getPayload();
            if (user == null) {
                return Optional.empty();
            }

            return Optional.of(PostOwnerDTO.builder()
                    .id(user.id())
                    .username(user.username())
                    .build());

        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    public Map<Integer, PostOwnerDTO> getOwnersByIds(List<Integer> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }

        IamResponse<IamOwnersDTO> response = restClient.post()
                .uri("/users/public/list")
                .headers(this::propagateTrustedUserHeaders)
                .body(new IamOwnersRequest(userIds))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        List<IamUserDTO> owners = Optional.ofNullable(response)
                .map(IamResponse::getPayload)
                .map(IamOwnersDTO::owners)
                .orElse(List.of());

        return owners.stream()
                .filter(Objects::nonNull)
                .filter(u -> u.id() != null)
                .map(u -> PostOwnerDTO.builder()
                        .id(u.id())
                        .username(u.username())
                        .build())
                .collect(Collectors.toMap(
                        PostOwnerDTO::id,
                        Function.identity(),
                        (a, b) -> a
                ));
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
