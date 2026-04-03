package com.posthub.iamservice.model.constants;

public final class AuthenticationConstants {

    public static final String USER_ID = "userId";
    public static final String USERNAME = "username";
    public static final String USER_EMAIL = "email";
    public static final String USER_REGISTRATION_STATUS = "userRegistrationStatus";
    public static final String LAST_UPDATE = "lastUpdate";
    public static final String ROLE = "role";

    public static final String X_USER_ID_HEADER = "X-User-Id";
    public static final String X_USER_EMAIL_HEADER = "X-User-Email";
    public static final String X_USER_USERNAME_HEADER = "X-User-Username";
    public static final String X_USER_ROLES_HEADER = "X-User-Roles";

    public static final String GATEWAY_INTERNAL_HEADER = "X-Gateway-Auth";

    private AuthenticationConstants() {}
}
