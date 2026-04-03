package com.post_hub.audit_service.mapper;

import com.post_hub.audit_service.entity.ActionLog;
import com.posthub.contract.actionlog.ActionLogEvent;
import com.post_hub.audit_service.model.dto.ActionLogDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface ActionLogMapper {

    ActionLogDTO map(ActionLog log);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "isRead", ignore = true)
    @Mapping(target = "eventVersion", source = "version")
    ActionLog mapKafkaMessageToEntity(ActionLogEvent message);
}
