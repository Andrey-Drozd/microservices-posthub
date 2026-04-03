package com.posthub.iamservice.model.dto.user;

import lombok.Builder;

import java.io.Serializable;

@Builder
public record UserOwnerDTO(
        Integer id,
        String username
) implements Serializable {}
