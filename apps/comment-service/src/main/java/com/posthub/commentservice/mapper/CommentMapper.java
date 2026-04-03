package com.posthub.commentservice.mapper;

import com.posthub.commentservice.model.dto.comment.CommentDTO;
import com.posthub.commentservice.model.dto.post.PostOwnerDTO;
import com.posthub.commentservice.model.entity.Comment;
import com.posthub.commentservice.model.request.comment.CommentRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface CommentMapper {

    @Mapping(target = "id", source = "comment.id")
    @Mapping(target = "postId", source = "comment.postId")
    @Mapping(target = "owner", source = "owner")
    CommentDTO toCommentDTO(Comment comment, PostOwnerDTO owner);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "created", ignore = true)
    @Mapping(target = "updated", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "authorUserId", source = "authorUserId")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "postId", source = "request.postId")
    Comment createComment(Integer authorUserId, String createdBy, CommentRequest request);
}
