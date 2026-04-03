package com.post_hub.audit_service.model.dto;

import lombok.Builder;

import java.io.Serializable;
import java.util.List;

@Builder
public record ActionLogUpdateResultDTO(
        int updatedCount,
        List<Integer> updatedIds,
        List<Integer> skippedIds
) implements Serializable {}
