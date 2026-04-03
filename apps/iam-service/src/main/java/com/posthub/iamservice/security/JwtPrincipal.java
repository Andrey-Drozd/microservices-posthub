package com.posthub.iamservice.security;

import java.security.Principal;

public record JwtPrincipal(
        Integer userId,
        String email
) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
