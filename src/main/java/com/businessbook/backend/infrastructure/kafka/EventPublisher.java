package com.businessbook.backend.infrastructure.kafka;

import com.businessbook.backend.infrastructure.event.DomainEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publisher for domain events to Kafka.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publish(String topic, DomainEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            String key = event.getAggregateId() != null ? event.getAggregateId().toString() : null;

            kafkaTemplate.send(topic, key, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish event {} to topic {}: {}",
                                    event.getEventType(), topic, ex.getMessage());
                        } else {
                            log.debug("Published event {} to topic {} partition {} offset {}",
                                    event.getEventType(), topic,
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset());
                        }
                    });
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event {}: {}", event.getEventType(), e.getMessage());
        }
    }

    public void publishOrganizationEvent(DomainEvent event) {
        publish(KafkaTopicConfig.ORGANIZATION_EVENTS, event);
    }

    public void publishReviewEvent(DomainEvent event) {
        publish(KafkaTopicConfig.REVIEW_EVENTS, event);
    }

    public void publishAnalyticsEvent(DomainEvent event) {
        publish(KafkaTopicConfig.ANALYTICS_EVENTS, event);
    }
}
