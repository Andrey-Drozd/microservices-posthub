package com.post_hub.audit_service.utils.enum_converter;

import com.posthub.contract.actionlog.PostHubService;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class PostHubServiceConverter implements AttributeConverter<PostHubService, String> {

    @Override
    public String convertToDatabaseColumn(PostHubService attribute) {
        return attribute == null ? PostHubService.UNDEFINED_SERVICE.getValue() : attribute.getValue();
    }

    @Override
    public PostHubService convertToEntityAttribute(String dbData) {
        return PostHubService.fromValue(dbData);
    }
}
