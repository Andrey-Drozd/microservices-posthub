package com.posthub.contract.actionlog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionLogEvent {

    @Builder.Default
    private String version = "v1";

    @NotBlank
    private String correlationId;

    @NotNull
    private Integer userId;

    private ActionType actionType;

    private PriorityType priorityType;

    private PostHubService service;

    private String message;
}
