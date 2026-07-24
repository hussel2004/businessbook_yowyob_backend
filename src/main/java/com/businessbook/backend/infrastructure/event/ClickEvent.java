package com.businessbook.backend.infrastructure.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ClickEvent extends DomainEvent {

    private String targetType;
    private UUID targetId;
    private String clickType; // phone, website, whatsapp, email, directions
    private UUID actorId;
    private String sessionId;

    public ClickEvent(UUID eventId, String targetType, UUID targetId, String clickType, UUID actorId,
            String sessionId) {
        super("analytics.click", targetType, targetId);
        this.targetType = targetType;
        this.targetId = targetId;
        this.clickType = clickType;
        this.actorId = actorId;
        this.sessionId = sessionId;
    }

    public static ClickEvent of(String targetType, UUID targetId, String clickType, UUID actorId, String sessionId) {
        return new ClickEvent(UUID.randomUUID(), targetType, targetId, clickType, actorId, sessionId);
    }
}
