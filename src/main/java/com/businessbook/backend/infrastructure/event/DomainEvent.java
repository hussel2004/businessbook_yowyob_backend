package com.businessbook.backend.infrastructure.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class for all domain events.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class DomainEvent {

    private UUID eventId;
    private String eventType;
    private Instant timestamp;
    private String aggregateType;
    private UUID aggregateId;

    protected DomainEvent(String eventType, String aggregateType, UUID aggregateId) {
        this.eventId = UUID.randomUUID();
        this.eventType = eventType;
        this.timestamp = Instant.now();
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
    }
}
