package com.businessbook.backend.adapter.in.web.dto;

import java.time.LocalDate;

public record AnalyticsDailyResponse(
        LocalDate date,
        Integer views,
        Integer uniqueViews,
        Integer clicksPhone,
        Integer clicksWebsite,
        Integer clicksWhatsapp,
        Integer clicksEmail,
        Integer clicksDirections,
        Integer searchAppearances,
        Integer favoritesAdded,
        Integer shares) {
}
