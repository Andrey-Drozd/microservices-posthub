package com.post_hub.audit_service.model.dto;

import com.posthub.contract.actionlog.ActionType;
import com.posthub.contract.actionlog.PostHubService;
import com.posthub.contract.actionlog.PriorityType;
import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;

@Builder
public record ActionLogDTO(
        Integer id,
        Integer userId,
        ActionType actionType,
        PriorityType priorityType,
        PostHubService service,
        String correlationId,
        String eventVersion,
        LocalDateTime createdAt,
        String message,
        Boolean isRead
) implements Serializable {}
