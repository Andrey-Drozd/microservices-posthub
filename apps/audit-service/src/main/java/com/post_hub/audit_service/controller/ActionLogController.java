package com.post_hub.audit_service.controller;

import com.post_hub.audit_service.model.constant.ApiLogMessage;
import com.post_hub.audit_service.model.dto.ActionLogDTO;
import com.post_hub.audit_service.model.dto.ActionLogUpdateResultDTO;
import com.post_hub.audit_service.model.response.PaginationResponse;
import com.post_hub.audit_service.model.response.UtilsResponse;
import com.post_hub.audit_service.model.request.ActionLogIsReadRequest;
import com.post_hub.audit_service.service.ActionLogService;
import com.post_hub.audit_service.utils.ApiUtils;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("${end_points.actionLogs}")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ActionLogController {

    private final ActionLogService service;

    @GetMapping("${end_points.id}")
    public ResponseEntity<UtilsResponse<ActionLogDTO>> getActionLogById(
            @PathVariable("id") Integer logId,
            @RequestParam(name = "userId", required = false) Integer userId
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        return ResponseEntity.ok(service.getActionLogById(logId, userId));
    }

    @GetMapping("${end_points.all}")
    public ResponseEntity<UtilsResponse<PaginationResponse<ActionLogDTO>>> findAllActionLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        Pageable pageable = PageRequest.of(page, limit);
        return ResponseEntity.ok(service.findAllActionLogs(pageable));
    }

    @PutMapping("${end_points.markAsRead}")
    public ResponseEntity<UtilsResponse<ActionLogUpdateResultDTO>> markAsRead(
            @Valid @RequestBody ActionLogIsReadRequest request
    ) {
        log.trace(ApiLogMessage.NAME_OF_CURRENT_METHOD.getValue(), ApiUtils.getMethodName());

        return ResponseEntity.ok(service.markAsRead(request));
    }
}
