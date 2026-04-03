package com.posthub.commentservice.kafka;

import com.posthub.commentservice.kafka.model.KafkaLogMessage;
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

    public void sendCommentCreatedMessage(Integer userId, Integer commentId) {

        producer.send(ActionLogEvent.builder()
                .correlationId(getCorrelationId())
                .userId(userId)
                .actionType(ActionType.CREATE)
                .priorityType(PriorityType.HIGH)
                .service(PostHubService.COMMENT_SERVICE)
                .message(KafkaLogMessage.COMMENT_CREATED.format(userId, commentId))
                .build());
    }

    private static String getCorrelationId() {

        String value = MDC.get("correlationId");

        return (value == null || value.isBlank())
                ? UUID.randomUUID().toString()
                : value;
    }
}
