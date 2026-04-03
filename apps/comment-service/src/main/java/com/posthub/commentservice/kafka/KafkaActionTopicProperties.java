package com.posthub.commentservice.kafka;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "kafka.topic.action")
public record KafkaActionTopicProperties(@NotBlank String logs) {
}
