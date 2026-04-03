package com.posthub.commentservice.utils;

import com.posthub.commentservice.model.constants.ApiConstants;
import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpHeaders;

import java.util.UUID;

public class ApiUtils {
    public static String getMethodName() {
        try {
            return Thread.currentThread()
                    .getStackTrace()[2]
                    .getMethodName();
        } catch (Exception cause) {
            return ApiConstants.UNDEFINED;
        }
    }

    public static Cookie createAuthCookie(String token) {

        Cookie authorizationCookie = new Cookie(HttpHeaders.AUTHORIZATION, token);

        authorizationCookie.setHttpOnly(true);
        authorizationCookie.setSecure(true);
        authorizationCookie.setPath("/");
        authorizationCookie.setMaxAge(300);

        return authorizationCookie;
    }

    public static String generateUuidWithoutDash() {
        return UUID
                .randomUUID()
                .toString()
                .replaceAll("-", "");
    }
}
