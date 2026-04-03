package com.posthub.iamservice.controller;

import com.posthub.iamservice.model.constants.ApiLogMessage;
import com.posthub.iamservice.model.dto.user.UserDTO;
import com.posthub.iamservice.model.dto.user.UserOwnerDTO;
import com.posthub.iamservice.model.dto.user.UserOwnersDTO;
import com.posthub.iamservice.model.dto.user.UserOwnersRequest;
import com.posthub.iamservice.model.dto.user.UserSearchDTO;
import com.posthub.iamservice.model.request.user.UpdateUserRequest;
import com.posthub.iamservice.model.request.user.UserSearchRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.model.response.PaginationResponse;
import com.posthub.iamservice.service.UserService;
import com.posthub.iamservice.utils.ApiUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Users",
        description = "Операции с пользователями: получение, обновление, удаление, список и поиск"
)
@RequestMapping("${user.endpoints.users}")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("${user.endpoints.privateId}")
    @Operation(
            summary = "Получить private-профиль пользователя по ID",
            description = "Возвращает расширенные данные пользователя. Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<UserDTO>> getPrivateUserById(
            @PathVariable(name = "id") @NotNull @Positive Integer userId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserDTO> response = userService.getById(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @GetMapping("${user.endpoints.publicId}")
    @Operation(
            summary = "Получить public-профиль пользователя по ID",
            description = "Возвращает минимальную информацию о пользователе (public). Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<UserOwnerDTO>> getPublicUserById(
            @PathVariable(name = "id") @NotNull @Positive Integer userId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserOwnerDTO> response = userService.getOwnerById(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PostMapping("${user.endpoints.publicList}")
    @Operation(
            summary = "Получить public-профили пользователей пачкой",
            description = "Возвращает минимальные данные пользователей (public) для списка ID. " +
                    "Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<UserOwnersDTO>> getPublicUsersByIds(
            @Valid @RequestBody UserOwnersRequest request
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserOwnersDTO> response = userService.getOwnersByIds(request.ids());

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PutMapping("${user.endpoints.privateId}")
    @Operation(
            summary = "Обновить пользователя",
            description = "Обновляет данные пользователя по ID. Требуется авторизация (JWT Bearer). " +
                    "Права на изменение проверяются на уровне сервиса/бизнес-логики."
    )
    public ResponseEntity<IamResponse<UserDTO>> updateUserById(
            @PathVariable(name = "id") @NotNull @Positive Integer userId,
            @RequestBody @Valid UpdateUserRequest request
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<UserDTO> response = userService.updateUser(userId, request);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @DeleteMapping("${user.endpoints.privateId}")
    @Operation(
            summary = "Удалить пользователя (soft delete)",
            description = "Помечает пользователя как удалённого (soft delete) по ID. Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<Void> softDeleteUser(
            @PathVariable(name = "id") @NotNull @Positive Integer userId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        userService.softDeleteUser(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .build();
    }

    @GetMapping("${user.endpoints.privateAll}")
    @Operation(
            summary = "Список пользователей (пагинация)",
            description = "Возвращает список пользователей с пагинацией. Параметры: page (номер страницы), limit (размер страницы). " +
                    "Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<UserSearchDTO>>> getAllUsers(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);

        IamResponse<PaginationResponse<UserSearchDTO>> response = userService.findAllUsers(pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PostMapping("${user.endpoints.privateSearch}")
    @Operation(
            summary = "Поиск пользователей (фильтры + пагинация)",
            description = "Ищет пользователей по фильтрам из тела запроса и возвращает результат с пагинацией. " +
                    "Параметры: page (номер страницы), limit (размер страницы). Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<UserSearchDTO>>> searchUsers(
            @RequestBody @Valid UserSearchRequest request,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);

        IamResponse<PaginationResponse<UserSearchDTO>> response = userService.searchUsers(request, pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }
}
