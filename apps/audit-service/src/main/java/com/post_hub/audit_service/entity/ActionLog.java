package com.post_hub.audit_service.entity;

import com.posthub.contract.actionlog.ActionType;
import com.posthub.contract.actionlog.PostHubService;
import com.posthub.contract.actionlog.PriorityType;
import com.post_hub.audit_service.utils.enum_converter.PostHubServiceConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@Entity
@Table(name = "action_logs")
public class ActionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_read", nullable = false, insertable = false)
    private Boolean isRead;

    @Column(name = "message", nullable = false, length = 255, updatable = false)
    private String message;

    @Column(name = "correlation_id", length = 64, updatable = false)
    private String correlationId;

    @Column(name = "event_version", nullable = false, length = 10, updatable = false)
    private String eventVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 55, updatable = false)
    private ActionType actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_type", nullable = false, length = 55, updatable = false)
    private PriorityType priorityType;

    @Convert(converter = PostHubServiceConverter.class)
    @Column(name = "service", nullable = false, length = 55, updatable = false)
    private PostHubService service;
}
