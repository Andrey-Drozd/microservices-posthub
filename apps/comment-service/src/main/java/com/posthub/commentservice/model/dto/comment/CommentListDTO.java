package com.posthub.commentservice.model.dto.comment;

import java.io.Serializable;
import java.util.List;

public record CommentListDTO(
        List<CommentDTO> comments
) implements Serializable {}
