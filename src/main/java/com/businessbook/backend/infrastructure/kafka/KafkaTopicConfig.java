package com.businessbook.backend.infrastructure.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * Kafka topic configuration.
 */
@Configuration
@ConditionalOnProperty(name = "spring.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaTopicConfig {

    public static final String ORGANIZATION_EVENTS = "organization.events";
    public static final String REVIEW_EVENTS = "review.events";
    public static final String ANALYTICS_EVENTS = "analytics.events";

    @Bean
    public NewTopic organizationEventsTopic() {
        return TopicBuilder.name(ORGANIZATION_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic reviewEventsTopic() {
        return TopicBuilder.name(REVIEW_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic analyticsEventsTopic() {
        return TopicBuilder.name(ANALYTICS_EVENTS)
                .partitions(6)
                .replicas(1)
                .build();
    }
}
