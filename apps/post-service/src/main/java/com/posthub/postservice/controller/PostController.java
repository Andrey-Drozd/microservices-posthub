package com.posthub.postservice.controller;

import com.posthub.postservice.config.PostEndpointsProperties;
import com.posthub.postservice.model.constants.ApiLogMessage;
import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.dto.post.PostSearchDTO;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.PostSearchRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.model.response.PaginationResponse;
import com.posthub.postservice.service.PostFacade;
import com.posthub.postservice.utils.ApiUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Posts",
        description = "Операции с постами: создание, чтение, обновление, удаление, поиск и пагинация"
)
@RequestMapping("${post.endpoints.posts}")
public class PostController {
    private final PostFacade postFacade;
    private final PostEndpointsProperties endpoints;

    public PostController(PostFacade postFacade, PostEndpointsProperties endpoints) {
        this.postFacade = postFacade;
        this.endpoints = endpoints;
    }

    @PostMapping("${post.endpoints.create}")
    @Operation(
            summary = "Создать пост",
            description = "Создаёт новый пост. Требуется авторизация (JWT Bearer). " +
                    "Пользователь (author) определяется из токена."
    )
    public ResponseEntity<IamResponse<PostDTO>> createPost(@RequestBody @Valid PostRequest postRequest) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<PostDTO> response = postFacade.createPost(postRequest);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @GetMapping("${post.endpoints.id}")
    @Operation(
            summary = "Получить пост по ID",
            description = "Возвращает пост по идентификатору. Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PostDTO>> getPostById(
            @PathVariable(name = "id") Integer postId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<PostDTO> response = postFacade.getById(postId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @GetMapping("${post.endpoints.id}/exists")
    public ResponseEntity<Void> existsPostById(@PathVariable(name = "id") Integer postId) {
        if (postFacade.existsById(postId)) {
            return ResponseEntity.ok().build();
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @PutMapping("${post.endpoints.id}")
    @Operation(
            summary = "Обновить пост",
            description = "Обновляет данные поста по ID. Требуется авторизация (JWT Bearer). " +
                    "Права на изменение проверяются на уровне сервиса/бизнес-логики."
    )
    public ResponseEntity<IamResponse<PostDTO>> updatePostId(
           @PathVariable(name = "id") Integer postId,
           @RequestBody @Valid UpdatePostRequest request
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<PostDTO> response = postFacade.updatePost(postId, request);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @DeleteMapping("${post.endpoints.id}")
    @Operation(
            summary = "Удалить пост (soft delete)",
            description = "Помечает пост как удалённый (soft delete) по ID. Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<Void> softDeletePost(@PathVariable(name = "id") Integer postId) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        postFacade.softDeletePost(postId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .build();
    }

    @GetMapping("${post.endpoints.all}")
    @Operation(
            summary = "Список постов (пагинация)",
            description = "Возвращает список постов с пагинацией. Параметры: page (номер страницы), limit (размер страницы). " +
                    "Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<PostSearchDTO>>> getAllPosts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);

        IamResponse<PaginationResponse<PostSearchDTO>> response = postFacade.findAllPosts(pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @GetMapping("${post.endpoints.my}")
    @Operation(
            summary = "Список моих постов (пагинация)",
            description = "Возвращает посты текущего пользователя с пагинацией. " +
                    "Параметры: page (номер страницы), limit (размер страницы). Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<PostSearchDTO>>> getMyPosts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);
        IamResponse<PaginationResponse<PostSearchDTO>> response = postFacade.findAllMyPosts(pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PostMapping("${post.endpoints.search}")
    @Operation(
            summary = "Поиск постов (фильтры + пагинация)",
            description = "Ищет посты по фильтрам из тела запроса и возвращает результат с пагинацией. " +
                    "Параметры: page (номер страницы), limit (размер страницы). Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<PostSearchDTO>>> searchPost(
        @RequestBody @Valid PostSearchRequest request,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "limit" , defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);

        IamResponse<PaginationResponse<PostSearchDTO>> response = postFacade.searchPosts(request, pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PostMapping("${post.endpoints.mySearch}")
    @Operation(
            summary = "Поиск моих постов (фильтры + пагинация)",
            description = "Ищет посты текущего пользователя по фильтрам из тела запроса и возвращает результат с пагинацией. " +
                    "Параметры: page (номер страницы), limit (размер страницы). Требуется авторизация (JWT Bearer)."
    )
    public ResponseEntity<IamResponse<PaginationResponse<PostSearchDTO>>> searchMyPosts(
            @RequestBody @Valid PostSearchRequest request,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "limit" , defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);
        IamResponse<PaginationResponse<PostSearchDTO>> response = postFacade.searchMyPosts(request, pageable);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }
}
