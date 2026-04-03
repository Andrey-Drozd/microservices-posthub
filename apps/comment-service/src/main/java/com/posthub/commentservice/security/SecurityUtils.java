package com.posthub.commentservice.security;

import com.posthub.commentservice.model.constants.ApiErrorMessage;
import com.posthub.commentservice.model.exception.InvalidDataException;
import com.posthub.commentservice.service.model.IamServiceUserRole;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static Optional<Integer> getCurrentUserIdOptional() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !(auth.getPrincipal() instanceof JwtPrincipal principal)) {
            return Optional.empty();
        }

        return Optional.ofNullable(principal.userId());
    }

    public static Integer getCurrentUserId() {
        return getCurrentUserIdOptional()
                .orElseThrow(() -> new InvalidDataException(
                        ApiErrorMessage.USER_ID_NOT_FOUND_IN_TOKEN.getMessage()
                ));
    }

    public static boolean isAuthenticated() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }

    public static boolean hasAnyAuthority(String... authorities) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || authorities == null || authorities.length == 0) {
            return false;
        }

        Set<String> required = Set.of(authorities);

        return auth.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(required::contains);
    }

    public static boolean hasAnyAuthority(IamServiceUserRole... roles) {

        if (roles == null || roles.length == 0) {
            return false;
        }

        String[] authorities = Arrays.stream(roles)
                .filter(Objects::nonNull)
                .map(IamServiceUserRole::getRole)
                .toArray(String[]::new);

        return authorities.length > 0 && hasAnyAuthority(authorities);
    }
}
