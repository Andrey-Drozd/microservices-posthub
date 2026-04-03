package com.post_hub.audit_service.service;

import com.posthub.contract.actionlog.ActionLogEvent;
import com.post_hub.audit_service.model.dto.ActionLogDTO;
import com.post_hub.audit_service.model.dto.ActionLogUpdateResultDTO;
import com.post_hub.audit_service.model.response.PaginationResponse;
import com.post_hub.audit_service.model.response.UtilsResponse;
import com.post_hub.audit_service.model.request.ActionLogIsReadRequest;
import org.springframework.data.domain.Pageable;

public interface ActionLogService {

    UtilsResponse<ActionLogDTO> getActionLogById(Integer logId, Integer userId);

    UtilsResponse<PaginationResponse<ActionLogDTO>> findAllActionLogs(Pageable pageable);

    UtilsResponse<ActionLogUpdateResultDTO> markAsRead(ActionLogIsReadRequest request);

    void saveLogFromKafkaMessage(ActionLogEvent message);
}
