package com.posthub.commentservice.model.dto.post;

import lombok.Builder;

import java.io.Serializable;

@Builder
public record PostOwnerDTO(
        Integer id,
        String username
) implements Serializable {}
