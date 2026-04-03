package com.post_hub.audit_service.kafka;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.posthub.contract.actionlog.ActionLogEvent;
import com.post_hub.audit_service.service.ActionLogService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Set;

@Slf4j
@Component
public class MessageConsumer {

    private final ActionLogService actionLogService;
    private final ObjectReader messageReader;
    private final Validator validator;

    public MessageConsumer(ActionLogService actionLogService, ObjectMapper objectMapper, Validator validator) {

        this.actionLogService = actionLogService;
        this.validator = validator;

        this.messageReader = objectMapper.readerFor(ActionLogEvent.class)
                .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .with(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE);
    }

    @KafkaListener(
            topics = "${kafka.topic.action.logs}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void handleActionLogMessage(ConsumerRecord<String, String> record) throws Exception {

        String json = record.value();
        ActionLogEvent message = messageReader.readValue(json);

        Set<ConstraintViolation<ActionLogEvent>> violations = validator.validate(message);

        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("ActionLogEvent validation failed", violations);
        }

        actionLogService.saveLogFromKafkaMessage(message);

        log.debug(
                "Kafka message processed. topic={}, partition={}, offset={}",
                record.topic(),
                record.partition(),
                record.offset()
        );
    }
}
