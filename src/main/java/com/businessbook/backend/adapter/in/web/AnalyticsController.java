package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Analytics tracking and reporting")
public class AnalyticsController {

    private final AnalyticsUseCase analyticsUseCase;

    @PostMapping("/view")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Track a page view", description = "Log a view event for analytics")
    public Mono<Void> trackView(
            @Valid @RequestBody TrackViewRequest request,
            @AuthenticationPrincipal AuthenticatedUser user,
            ServerHttpRequest httpRequest) {
        var command = new AnalyticsUseCase.TrackEventCommand(
                request.targetType(),
                request.targetId(),
                AnalyticsEvent.EVENT_VIEW,
                user != null ? user.getId() : null,
                request.sessionId(),
                getClientIp(httpRequest),
                httpRequest.getHeaders().getFirst("User-Agent"),
                request.referrer(),
                request.utmSource(),
                request.utmMedium(),
                request.utmCampaign(),
                getDeviceType(httpRequest.getHeaders().getFirst("User-Agent")),
                null);
        return analyticsUseCase.trackView(command).then();
    }

    @PostMapping("/click/{type}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Track a click event", description = "Log a click event (phone, website, etc.)")
    public Mono<Void> trackClick(
            @PathVariable String type,
            @Valid @RequestBody TrackClickRequest request,
            @AuthenticationPrincipal AuthenticatedUser user,
            ServerHttpRequest httpRequest) {
        String eventType = switch (type) {
            case "phone" -> AnalyticsEvent.EVENT_CLICK_PHONE;
            case "website" -> AnalyticsEvent.EVENT_CLICK_WEBSITE;
            case "whatsapp" -> AnalyticsEvent.EVENT_CLICK_WHATSAPP;
            case "email" -> AnalyticsEvent.EVENT_CLICK_EMAIL;
            case "directions" -> AnalyticsEvent.EVENT_CLICK_DIRECTIONS;
            case "share" -> AnalyticsEvent.EVENT_SHARE;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type d'action inconnu : " + type);
        };

        var command = new AnalyticsUseCase.TrackEventCommand(
                request.targetType(),
                request.targetId(),
                eventType,
                user != null ? user.getId() : null,
                request.sessionId(),
                getClientIp(httpRequest),
                httpRequest.getHeaders().getFirst("User-Agent"),
                null, null, null, null,
                getDeviceType(httpRequest.getHeaders().getFirst("User-Agent")),
                null);
        return analyticsUseCase.trackClick(command).then();
    }

    @GetMapping("/organizations/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get organization analytics", description = "Owner dashboard data")
    public Mono<AnalyticsSummaryResponse> getOrganizationAnalytics(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();

        return analyticsUseCase.getOrganizationAnalytics(id, start, end)
                .map(summary -> new AnalyticsSummaryResponse(
                        summary.targetId().toString(),
                        summary.targetType(),
                        summary.startDate(),
                        summary.endDate(),
                        summary.totalViews(),
                        summary.uniqueViews(),
                        summary.totalClicks(),
                        summary.clicksPhone(),
                        summary.clicksWebsite(),
                        summary.clicksWhatsapp(),
                        summary.clicksEmail(),
                        summary.clicksDirections(),
                        summary.searchAppearances(),
                        summary.favorites(),
                        summary.shares()));
    }

    @GetMapping("/organizations/{id}/daily")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get daily analytics", description = "Daily breakdown of analytics")
    public Flux<AnalyticsDailyResponse> getDailyAnalytics(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate end = endDate != null ? endDate : LocalDate.now();

        return analyticsUseCase.getDailyAnalytics(AnalyticsEvent.TARGET_ORGANIZATION, id, start, end)
                .map(daily -> new AnalyticsDailyResponse(
                        daily.getDate(),
                        daily.getViews(),
                        daily.getUniqueViews(),
                        daily.getClicksPhone(),
                        daily.getClicksWebsite(),
                        daily.getClicksWhatsapp(),
                        daily.getClicksEmail(),
                        daily.getClicksDirections(),
                        daily.getSearchAppearances(),
                        daily.getFavoritesAdded(),
                        daily.getShares()));
    }

    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        var address = request.getRemoteAddress();
        return address != null ? address.getAddress().getHostAddress() : null;
    }

    private String getDeviceType(String userAgent) {
        if (userAgent == null)
            return "unknown";
        userAgent = userAgent.toLowerCase();
        if (userAgent.contains("mobile") || userAgent.contains("android") || userAgent.contains("iphone")) {
            return "mobile";
        } else if (userAgent.contains("tablet") || userAgent.contains("ipad")) {
            return "tablet";
        }
        return "desktop";
    }
}
