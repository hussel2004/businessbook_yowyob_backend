package com.businessbook.backend.adapter.out.search;

import com.businessbook.backend.domain.search.port.out.SearchRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "elasticsearch.enabled", havingValue = "true", matchIfMissing = false)
@SuppressWarnings("unused")
public class OrganizationIndexer {

    private final SearchRepository searchRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "organization.events", groupId = "search-service-group")
    public void consumeOrganizationEvent(String message) {
        try {
            log.debug("Received organization event: {}", message);
            com.fasterxml.jackson.databind.JsonNode event = objectMapper.readTree(message);
            String eventType = event.path("type").asText("UNKNOWN");
            String organizationId = event.path("organizationId").asText("UNKNOWN");

            log.info("Processing indexing for organization {} event type: {}", organizationId, eventType);

            // Note: Actual mapping to OrganizationDocument requires fully hydrated entity
            // Typically we might fetch the latest state from DB or trust the event payload
            // searchRepository.indexOrganization(mappedDoc).subscribe();

        } catch (Exception e) {
            log.error("Error processing organization event: {}", message, e);
        }
    }
}
