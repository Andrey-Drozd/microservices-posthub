package com.post_hub.audit_service.service.impl;

import com.post_hub.audit_service.entity.ActionLog;
import com.posthub.contract.actionlog.ActionLogEvent;
import com.post_hub.audit_service.mapper.ActionLogMapper;
import com.post_hub.audit_service.model.constant.ApiErrorMessage;
import com.post_hub.audit_service.model.dto.ActionLogDTO;
import com.post_hub.audit_service.model.dto.ActionLogUpdateResultDTO;
import com.post_hub.audit_service.model.request.ActionLogIsReadRequest;
import com.post_hub.audit_service.model.response.PaginationResponse;
import com.post_hub.audit_service.model.exception.NotFoundException;
import com.post_hub.audit_service.model.response.UtilsResponse;
import com.post_hub.audit_service.repository.ActionLogRepository;
import com.post_hub.audit_service.service.ActionLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActionLogServiceImpl implements ActionLogService {

    private final ActionLogRepository repository;
    private final ActionLogMapper mapper;

    @Override
    public UtilsResponse<ActionLogDTO> getActionLogById(Integer logId, Integer userId) {
        ActionLog actionLog;

        if (userId == null) {
            actionLog = repository.findById(logId)
                    .orElseThrow(() -> new NotFoundException(
                            ApiErrorMessage.NOT_FOUND_ACTION_LOG.getMessage(logId)
                    ));
        } else {
            actionLog = repository.findByIdAndUserId(logId, userId)
                    .orElseThrow(() -> new NotFoundException(
                            ApiErrorMessage.NOT_FOUND_LOG_USER.getMessage(logId, userId)
                    ));
        }

        return UtilsResponse.createSuccessful(mapper.map(actionLog));
    }

    @Override
    public UtilsResponse<PaginationResponse<ActionLogDTO>> findAllActionLogs(Pageable pageable) {
        Page<ActionLogDTO> page = repository.findAll(pageable)
                .map(mapper::map);

        PaginationResponse<ActionLogDTO> paginationResponse = new PaginationResponse<>(
                page.getContent(),
                new PaginationResponse.Pagination(
                        page.getTotalElements(),
                        pageable.getPageSize(),
                        page.getNumber() + 1,
                        page.getTotalPages()
                )
        );

        return UtilsResponse.createSuccessful(paginationResponse);
    }

    @Override
    @Transactional
    public UtilsResponse<ActionLogUpdateResultDTO> markAsRead(ActionLogIsReadRequest request) {
        Integer currentUserId = request.getUserId();

        List<Integer> requestedIds = request.getIds() == null ? List.of() : request.getIds();
        if (requestedIds.isEmpty()) {
            return UtilsResponse.createSuccessful(ActionLogUpdateResultDTO.builder()
                    .updatedCount(0)
                    .updatedIds(List.of())
                    .skippedIds(List.of())
                    .build());
        }

        List<ActionLog> logs = repository.findAllById(requestedIds);

        Set<Integer> foundIds = logs.stream()
                .map(ActionLog::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<Integer> notFoundIds = requestedIds.stream()
                .filter(id -> !foundIds.contains(id))
                .distinct()
                .toList();

        List<Integer> allowedIds = new ArrayList<>();
        List<Integer> skippedIds = new ArrayList<>();

        for (ActionLog log : logs) {
            Integer logId = log.getId();
            if (logId == null) {
                continue;
            }

            if (Objects.equals(log.getUserId(), currentUserId)) {
                allowedIds.add(logId);
            } else {
                skippedIds.add(logId);
            }
        }

        skippedIds.addAll(notFoundIds);

        int updatedCount = allowedIds.isEmpty() ? 0 : repository.setIsReadEqualsTrue(allowedIds);

        List<Integer> uniqueUpdated = new ArrayList<>(new HashSet<>(allowedIds));
        List<Integer> uniqueSkipped = new ArrayList<>(new HashSet<>(skippedIds));

        return UtilsResponse.createSuccessful(ActionLogUpdateResultDTO.builder()
                .updatedCount(updatedCount)
                .updatedIds(uniqueUpdated)
                .skippedIds(uniqueSkipped)
                .build());
    }

    @Override
    @Transactional
    public void saveLogFromKafkaMessage(ActionLogEvent message) {
        Objects.requireNonNull(message, "Kafka message must not be null");
        Objects.requireNonNull(message.getActionType(), "Kafka message.actionType must not be null");
        Objects.requireNonNull(message.getPriorityType(), "Kafka message.priorityType must not be null");
        Objects.requireNonNull(message.getService(), "Kafka message.service must not be null");
        Objects.requireNonNull(message.getMessage(), "Kafka message.message must not be null");

        ActionLog actionLog = mapper.mapKafkaMessageToEntity(message);

        if (actionLog.getEventVersion() == null || actionLog.getEventVersion().isBlank()) {
            actionLog.setEventVersion("v1");
        }

        String text = actionLog.getMessage();
        if (text != null && text.length() > 255) {
            actionLog.setMessage(text.substring(0, 255));
        }

        repository.save(actionLog);
    }
}
