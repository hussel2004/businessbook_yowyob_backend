package com.businessbook.backend.domain.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Analytics event model for tracking views, clicks, and other interactions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsEvent {

    public static final String TARGET_ORGANIZATION = "organization";
    public static final String TARGET_BRANCH = "branch";
    public static final String TARGET_SERVICE = "service";
    public static final String TARGET_POST = "post";

    public static final String EVENT_VIEW = "view";
    public static final String EVENT_CLICK_PHONE = "click_phone";
    public static final String EVENT_CLICK_WEBSITE = "click_website";
    public static final String EVENT_CLICK_WHATSAPP = "click_whatsapp";
    public static final String EVENT_CLICK_EMAIL = "click_email";
    public static final String EVENT_CLICK_DIRECTIONS = "click_directions";
    public static final String EVENT_SEARCH_APPEARANCE = "search_appearance";
    public static final String EVENT_FAVORITE = "favorite";
    public static final String EVENT_SHARE = "share";

    private UUID id;
    private String targetType;
    private UUID targetId;
    private String eventType;
    private UUID actorId;
    private String sessionId;
    private String ipAddress;
    private String userAgent;
    private String referrer;
    private String utmSource;
    private String utmMedium;
    private String utmCampaign;
    private String deviceType;
    private String countryCode;
    private String city;
    private String metadata;
    private Instant createdAt;
}
