package com.posthub.commentservice.model.dto.comment;

import com.posthub.commentservice.model.dto.post.PostOwnerDTO;
import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;

@Builder
public record CommentDTO(
        Integer id,
        Integer postId,
        PostOwnerDTO owner,
        String message,
        LocalDateTime created,
        LocalDateTime updated
) implements Serializable {}
