package com.posthub.commentservice.service;

import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.comment.CommentListDTO;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import com.posthub.commentservice.model.response.IamResponse;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;

public interface CommentService {

    @PreAuthorize("@commentAccess.canReadComment(#commentId)")
    IamResponse<CommentDTO> getById(@P("commentId") @NotNull Integer commentId);

    @PreAuthorize("@commentAccess.canReadComments()")
    IamResponse<CommentListDTO> getAllByPostId(@P("postId") @NotNull Integer postId);

    @PreAuthorize("@commentAccess.canCreateComment()")
    IamResponse<CommentDTO> createComment(@P("userId") @NotNull Integer userId, @NotNull CommentRequest request);
}
