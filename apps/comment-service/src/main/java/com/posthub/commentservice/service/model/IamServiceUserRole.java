package com.posthub.commentservice.service.model;

import lombok.Getter;

@Getter
public enum IamServiceUserRole {

    USER("USER"),
    ADMIN("ADMIN"),
    SUPER_ADMIN("SUPER_ADMIN");

    private final String role;

    IamServiceUserRole(String role) {
        this.role = role;
    }

    public static IamServiceUserRole fromName(String name) {
        return IamServiceUserRole.valueOf(name.toUpperCase());
    }
}
