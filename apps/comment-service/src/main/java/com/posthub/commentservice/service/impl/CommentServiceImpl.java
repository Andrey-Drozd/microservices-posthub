package com.posthub.commentservice.service.impl;

import com.posthub.commentservice.integration.iam.IamServiceClient;
import com.posthub.commentservice.integration.post.PostServiceClient;
import com.posthub.commentservice.kafka.KafkaMessageService;
import com.posthub.commentservice.mapper.CommentMapper;
import com.posthub.commentservice.model.constants.ApiErrorMessage;
import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.comment.CommentListDTO;
import com.posthub.commentservice.model.dto.post.PostOwnerDTO;
import com.posthub.commentservice.model.entity.Comment;
import com.posthub.commentservice.model.exception.NotFoundException;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import com.posthub.commentservice.model.response.IamResponse;
import com.posthub.commentservice.repository.CommentRepository;
import com.posthub.commentservice.service.CommentService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final KafkaMessageService kafkaMessageService;
    private final IamServiceClient iamServiceClient;
    private final PostServiceClient postServiceClient;

    @Override
    public IamResponse<CommentDTO> getById(@NotNull Integer commentId) {
        Comment comment = commentRepository.findByIdAndDeletedFalse(commentId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.COMMENT_NOT_FOUND_BY_ID.getMessage(commentId)
                ));

        PostOwnerDTO owner = iamServiceClient.getOwnerById(comment.getAuthorUserId())
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(comment.getAuthorUserId())
                ));

        CommentDTO result = commentMapper.toCommentDTO(comment, owner);

        return IamResponse.createSuccessful(result);
    }

    @Override
    public IamResponse<CommentListDTO> getAllByPostId(@NotNull Integer postId) {
        boolean postExists = postServiceClient.existsById(postId);

        if (!postExists) {
            throw new NotFoundException(ApiErrorMessage.POST_NOT_FOUND_BY_ID.getMessage(postId));
        }

        List<Comment> comments = commentRepository.findAllByPostIdAndDeletedFalse(postId);

        if (comments.isEmpty()) {
            return IamResponse.createSuccessful(new CommentListDTO(List.of()));
        }

        List<Integer> userIds = comments.stream()
                .map(Comment::getAuthorUserId)
                .distinct()
                .toList();

        var ownersByUserId = iamServiceClient.getOwnersByIds(userIds);

        List<CommentDTO> result = comments.stream()
                .map(comment -> {
                    PostOwnerDTO owner = ownersByUserId.get(comment.getAuthorUserId());

                    if (owner == null) {
                        throw new NotFoundException(ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(comment.getAuthorUserId()));
                    }

                    return commentMapper.toCommentDTO(comment, owner);
                })
                .toList();

        return IamResponse.createSuccessful(new CommentListDTO(result));
    }

    @Override
    public IamResponse<CommentDTO> createComment(@NotNull Integer userId, @NotNull CommentRequest request) {
        PostOwnerDTO owner = iamServiceClient.getOwnerById(userId)
                .orElseThrow(() -> new NotFoundException(ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)));

        boolean postExists = postServiceClient.existsById(request.getPostId());
        if (!postExists) {
            throw new NotFoundException(ApiErrorMessage.POST_NOT_FOUND_BY_ID.getMessage(request.getPostId()));
        }

        Comment comment = commentMapper.createComment(userId, owner.username(), request);
        Comment saved = commentRepository.save(comment);

        kafkaMessageService.sendCommentCreatedMessage(userId, saved.getId());

        CommentDTO result = commentMapper.toCommentDTO(saved, owner);

        return IamResponse.createSuccessful(result);
    }
}
