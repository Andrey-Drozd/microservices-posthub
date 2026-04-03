package com.post_hub.audit_service.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaConsumerStartupValidator implements InitializingBean {

    private final KafkaActionTopicProperties topicProperties;

    private final KafkaProperties kafkaProperties;

    @Override
    public void afterPropertiesSet() {

        String logsTopic = topicProperties.logs();

        if (logsTopic == null || logsTopic.isBlank()) {
            throw new IllegalStateException(
                    "Kafka topic not configured: kafka.topic.action.logs"
            );
        }

        String groupId = kafkaProperties.getConsumer().getGroupId();

        if (groupId == null || groupId.isBlank()) {
            throw new IllegalStateException(
                    "Kafka consumer group-id not configured: spring.kafka.consumer.group-id"
            );
        }

        log.info(
                "Kafka consumer configured. topic={}, groupId={}",
                logsTopic,
                groupId
        );
    }
}
