package com.posthub.commentservice.service;

import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.comment.CommentListDTO;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import com.posthub.commentservice.model.response.IamResponse;
import com.posthub.commentservice.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CommentFacade {

    private final CommentService commentService;

    public IamResponse<CommentDTO> getById(Integer commentId) {
        return commentService.getById(commentId);
    }

    public IamResponse<CommentListDTO> getAllByPostId(Integer postId) {
        return commentService.getAllByPostId(postId);
    }

    public IamResponse<CommentDTO> createComment(CommentRequest request) {
        Integer userId = SecurityUtils.getCurrentUserId();
        return commentService.createComment(userId, request);
    }
}
