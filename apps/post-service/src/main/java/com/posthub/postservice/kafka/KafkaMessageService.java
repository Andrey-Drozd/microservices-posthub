package com.posthub.postservice.kafka;

import com.posthub.postservice.kafka.model.KafkaLogMessage;
import com.posthub.contract.actionlog.ActionLogEvent;
import com.posthub.contract.actionlog.ActionType;
import com.posthub.contract.actionlog.PostHubService;
import com.posthub.contract.actionlog.PriorityType;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class KafkaMessageService {

    private final KafkaMessageProducer producer;

    public void sendPostCreatedMessage(Integer userId, Integer postId) {

        producer.send(ActionLogEvent.builder()
                .correlationId(getCorrelationId())
                .userId(userId)
                .actionType(ActionType.CREATE)
                .priorityType(PriorityType.HIGH)
                .service(PostHubService.POST_SERVICE)
                .message(KafkaLogMessage.POST_CREATED.format(userId, postId))
                .build());
    }

    public void sendPostUpdatedMessage(Integer userId, Integer postId) {

        producer.send(ActionLogEvent.builder()
                .correlationId(getCorrelationId())
                .userId(userId)
                .actionType(ActionType.UPDATE)
                .priorityType(PriorityType.MEDIUM)
                .service(PostHubService.POST_SERVICE)
                .message(KafkaLogMessage.POST_UPDATED.format(userId, postId))
                .build());
    }

    public void sendPostDeletedMessage(Integer userId, Integer postId) {

        producer.send(ActionLogEvent.builder()
                .correlationId(getCorrelationId())
                .userId(userId)
                .actionType(ActionType.DELETE)
                .priorityType(PriorityType.LOW)
                .service(PostHubService.POST_SERVICE)
                .message(KafkaLogMessage.POST_DELETED.format(userId, postId))
                .build());
    }

    private static String getCorrelationId() {

        String value = MDC.get("correlationId");

        return (value == null || value.isBlank())
                ? UUID.randomUUID().toString()
                : value;
    }
}
