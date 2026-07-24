package com.businessbook.backend.domain.analytics.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Daily aggregated analytics for a target entity.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsDaily {

    private UUID id;
    private String targetType;
    private UUID targetId;
    private LocalDate date;
    private Integer views;
    private Integer uniqueViews;
    private Integer clicksPhone;
    private Integer clicksWebsite;
    private Integer clicksWhatsapp;
    private Integer clicksEmail;
    private Integer clicksDirections;
    private Integer searchAppearances;
    private Integer favoritesAdded;
    private Integer shares;

    public static AnalyticsDaily empty(String targetType, UUID targetId, LocalDate date) {
        return AnalyticsDaily.builder()
                .targetType(targetType)
                .targetId(targetId)
                .date(date)
                .views(0)
                .uniqueViews(0)
                .clicksPhone(0)
                .clicksWebsite(0)
                .clicksWhatsapp(0)
                .clicksEmail(0)
                .clicksDirections(0)
                .searchAppearances(0)
                .favoritesAdded(0)
                .shares(0)
                .build();
    }
}
