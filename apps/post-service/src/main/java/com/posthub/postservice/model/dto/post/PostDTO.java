package com.posthub.postservice.model.dto.post;

import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;

@Builder
public record PostDTO(
        Integer id,
        String title,
        String content,
        Integer likes,
        LocalDateTime created,
        String createdBy
) implements Serializable {}
