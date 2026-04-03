package com.posthub.commentservice.kafka;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaProducerStartupValidator implements InitializingBean {

    private final KafkaActionTopicProperties topicProperties;

    @Override
    public void afterPropertiesSet() {

        String logsTopic = topicProperties.logs();

        if (logsTopic == null || logsTopic.isBlank()) {

            throw new IllegalStateException("Kafka topic not configured: kafka.topic.action.logs");
        }

        log.info("Kafka producer configured. topic={}", logsTopic);
    }
}
