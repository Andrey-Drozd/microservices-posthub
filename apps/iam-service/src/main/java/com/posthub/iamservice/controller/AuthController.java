package com.posthub.iamservice.controller;

import com.posthub.iamservice.model.constants.ApiLogMessage;
import com.posthub.iamservice.model.dto.user.UserProfileDTO;
import com.posthub.iamservice.model.request.post.RefreshTokenRequest;
import com.posthub.iamservice.model.request.user.LoginRequest;
import com.posthub.iamservice.model.request.user.RegistrationUserRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.service.AuthService;
import com.posthub.iamservice.utils.ApiUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Validated
@Tag(
        name = "Auth",
        description = "Аутентификация и регистрация пользователей (получение/обновление токенов)"
)
@RequestMapping("${auth.endpoints.auth}")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("${auth.endpoints.login}")
    @Operation(
            summary = "Вход (логин)",
            description = "Аутентифицирует пользователя по email/паролю и возвращает профиль пользователя. " +
                    "Access-token (JWT) также записывается в HttpOnly cookie и/или может использоваться через заголовок Authorization.",
            security = {}
    )
    public ResponseEntity<IamResponse<UserProfileDTO>> login(
            @Valid @RequestBody LoginRequest request,

            HttpServletResponse response
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserProfileDTO> result = authService.login(request);

        Cookie authorizationCookie = ApiUtils.createAuthCookie(result.getPayload().token());

        response.addCookie(authorizationCookie);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(result);
    }

    @PostMapping("${auth.endpoints.refresh}")
    @Operation(
            summary = "Обновить access-token",
            description = "Выдаёт новый access-token по refresh-token. Используется, когда access-token истёк, без повторного логина.",
            security = {}
    )
    public ResponseEntity<IamResponse<UserProfileDTO>> refreshToken(
            @RequestBody @Valid RefreshTokenRequest refreshToken,
            HttpServletResponse response
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserProfileDTO> result = authService.refreshAccessToken(refreshToken.getRefreshToken());

        Cookie authorizationCookie = ApiUtils.createAuthCookie(result.getPayload().token());
        response.addCookie(authorizationCookie);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(result);
    }

    @PostMapping("${auth.endpoints.registration}")
    @Operation(
            summary = "Регистрация пользователя",
            description = "Регистрирует нового пользователя и возвращает профиль. После успешной регистрации выдаётся access-token (JWT).",
            security = {}
    )
    public ResponseEntity<IamResponse<UserProfileDTO>> registration(
                @RequestBody @Valid RegistrationUserRequest request,
                HttpServletResponse response
            ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserProfileDTO> result = authService.registrationUser(request);
        Cookie authorizationCookie = ApiUtils.createAuthCookie(result.getPayload().token());
        response.addCookie(authorizationCookie);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(result);
    }
}
