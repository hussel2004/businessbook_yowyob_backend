package com.businessbook.backend.domain.analytics.model;

import java.time.LocalDate;
import java.util.UUID;

public record AnalyticsSummary(
        UUID targetId,
        String targetType,
        LocalDate periodStart,
        LocalDate periodEnd,
        long totalViews,
        long uniqueViews,
        long totalClicks,
        long clicksPhone,
        long clicksWebsite,
        long clicksWhatsapp,
        long clicksEmail,
        long clicksDirections,
        long searchAppearances,
        long favoritesAdded,
        long shares) {
}
