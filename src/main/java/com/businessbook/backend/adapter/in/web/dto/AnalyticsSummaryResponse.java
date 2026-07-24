package com.businessbook.backend.adapter.in.web.dto;

import java.time.LocalDate;

public record AnalyticsSummaryResponse(
                String targetId,
                String targetType,
                LocalDate startDate,
                LocalDate endDate,
                Long totalViews,
                Long uniqueVisitors,
                Long totalClicks,
                Long phoneClicks,
                Long websiteClicks,
                Long whatsappClicks,
                Long emailClicks,
                Long directionsClicks,
                Long totalSearchImpressions,
                Long favorites,
                Long shares) {
}
