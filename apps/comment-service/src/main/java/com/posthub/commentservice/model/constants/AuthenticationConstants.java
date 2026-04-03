package com.posthub.commentservice.model.constants;

public final class AuthenticationConstants {

    public static final String X_USER_ID_HEADER = "X-User-Id";
    public static final String X_USER_EMAIL_HEADER = "X-User-Email";
    public static final String X_USER_USERNAME_HEADER = "X-User-Username";
    public static final String X_USER_ROLES_HEADER = "X-User-Roles";

    public static final String GATEWAY_INTERNAL_HEADER = "X-Gateway-Auth";

    private AuthenticationConstants() {}
}
