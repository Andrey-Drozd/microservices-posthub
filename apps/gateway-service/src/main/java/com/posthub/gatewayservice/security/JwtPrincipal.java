package com.posthub.gatewayservice.security;

import java.security.Principal;

public record JwtPrincipal(
        Integer userId,
        String email,
        String username
) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
