package com.posthub.postservice.model.dto.post;

import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;

@Builder
public record PostSearchDTO(
        Integer id,
        String title,
        String content,
        Integer likes,
        LocalDateTime created,
        Boolean isDeleted,
        String createdBy
) implements Serializable {}
