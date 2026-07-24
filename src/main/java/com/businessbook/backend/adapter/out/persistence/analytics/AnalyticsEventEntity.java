package com.businessbook.backend.adapter.out.persistence.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("analytics")
public class AnalyticsEventEntity {

    @Id
    private UUID id;

    @Column("target_type")
    private String targetType;

    @Column("target_id")
    private UUID targetId;

    @Column("event_type")
    private String eventType;

    @Column("actor_id")
    private UUID actorId;

    @Column("session_id")
    private String sessionId;

    @Column("ip_address")
    private String ipAddress;

    @Column("user_agent")
    private String userAgent;

    @Column("referrer")
    private String referrer;

    @Column("utm_source")
    private String utmSource;

    @Column("utm_medium")
    private String utmMedium;

    @Column("utm_campaign")
    private String utmCampaign;

    @Column("device_type")
    private String deviceType;

    @Column("country_code")
    private String countryCode;

    @Column("city")
    private String city;

    @Column("metadata")
    private String metadata;

    @Column("created_at")
    private Instant createdAt;
}
