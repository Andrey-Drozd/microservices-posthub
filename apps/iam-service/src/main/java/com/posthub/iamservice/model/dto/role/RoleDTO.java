package com.posthub.iamservice.model.dto.role;

import lombok.Builder;

import java.io.Serializable;

@Builder
public record RoleDTO(
        Integer id,
        String name
) implements Serializable {}
