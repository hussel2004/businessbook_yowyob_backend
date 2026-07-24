package com.businessbook.backend.infrastructure.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ViewEvent extends DomainEvent {

    private String targetType;
    private UUID targetId;
    private UUID actorId;
    private String sessionId;

    public ViewEvent(UUID eventId, String targetType, UUID targetId, UUID actorId, String sessionId) {
        super("analytics.view", targetType, targetId);
        this.targetType = targetType;
        this.targetId = targetId;
        this.actorId = actorId;
        this.sessionId = sessionId;
    }

    public static ViewEvent of(String targetType, UUID targetId, UUID actorId, String sessionId) {
        return new ViewEvent(UUID.randomUUID(), targetType, targetId, actorId, sessionId);
    }
}
