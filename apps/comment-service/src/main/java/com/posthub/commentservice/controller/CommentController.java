package com.posthub.commentservice.controller;

import com.posthub.commentservice.model.constants.ApiLogMessage;
import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.comment.CommentListDTO;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import com.posthub.commentservice.model.response.IamResponse;
import com.posthub.commentservice.service.CommentFacade;
import com.posthub.commentservice.utils.ApiUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "Comments",
        description = "Операции с комментариями: получение и создание"
)
@RequestMapping("${comment.endpoints.comments}")
public class CommentController {

    private final CommentFacade commentFacade;

    @GetMapping("${comment.endpoints.byPost}")
    @Operation(
            summary = "Получить комментарии по postId",
            description = "Возвращает список комментариев для указанного поста. Требуется авторизация."
    )
    public ResponseEntity<IamResponse<CommentListDTO>> getCommentsByPostId(
            @PathVariable(name = "postId") @NotNull @Positive Integer postId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<CommentListDTO> response = commentFacade.getAllByPostId(postId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @GetMapping("${comment.endpoints.id}")
    @Operation(
            summary = "Получить комментарий по ID",
            description = "Возвращает комментарий по идентификатору. Требуется авторизация (JWT Bearer). " +
                    "Доступ (владелец/админ) проверяется на уровне сервиса."
    )
    public ResponseEntity<IamResponse<CommentDTO>> getCommentById(
            @PathVariable(name = "id") @NotNull @Positive Integer commentId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<CommentDTO> response = commentFacade.getById(commentId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    @PostMapping("${comment.endpoints.create}")
    @Operation(
            summary = "Создать комментарий",
            description = "Создаёт комментарий к посту. Требуется авторизация (JWT Bearer). " +
                    "Автор комментария определяется из токена."
    )
    public ResponseEntity<IamResponse<CommentDTO>> createComment(
            @RequestBody @Valid CommentRequest request
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        IamResponse<CommentDTO> response = commentFacade.createComment(request);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }
}
