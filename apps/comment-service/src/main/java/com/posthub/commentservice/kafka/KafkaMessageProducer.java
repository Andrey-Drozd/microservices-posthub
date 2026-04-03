package com.posthub.commentservice.kafka;

import com.posthub.contract.actionlog.ActionLogEvent;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaMessageProducer {

    private final KafkaTemplate<String, ActionLogEvent> kafkaTemplate;
    private final Validator validator;
    private final KafkaActionTopicProperties topicProperties;

    @SuppressWarnings("ResultOfMethodCallIgnored")
    public void send(ActionLogEvent message) {
        sendAsync(message);
    }

    public CompletableFuture<SendResult<String, ActionLogEvent>> sendAsync(ActionLogEvent message) {

        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }

        Set<ConstraintViolation<ActionLogEvent>> violations = validator.validate(message);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("ActionLogEvent validation failed", violations);
        }

        String topic = topicProperties.logs();

        if (topic == null || topic.isBlank()) {
            throw new IllegalStateException("Kafka topic is not configured: kafka.topic.action.logs");
        }

        String key = message.getUserId() == null ? null : String.valueOf(message.getUserId());

        String correlationId = message.getCorrelationId();

        return kafkaTemplate.send(topic, key, message)

                .whenComplete((result, ex) -> {

                    if (ex != null) {
                        log.warn(
                                "Kafka send failed. topic={}, key={}, userId={}, correlationId={}",
                                topic,
                                key,
                                message.getUserId(),
                                correlationId,
                                ex
                        );
                        return;
                    }

                    log.debug(
                            "Kafka message sent. topic={}, key={}, partition={}, offset={}, correlationId={}",
                            topic,
                            key,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset(),
                            correlationId
                    );
                });
    }
}
