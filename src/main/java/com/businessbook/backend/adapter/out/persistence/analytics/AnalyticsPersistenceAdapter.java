package com.businessbook.backend.adapter.out.persistence.analytics;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.out.AnalyticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class AnalyticsPersistenceAdapter implements AnalyticsRepository {

    private final AnalyticsEventR2dbcRepository eventRepository;
    private final AnalyticsDailyR2dbcRepository dailyRepository;
    private final AnalyticsEventMapper eventMapper;
    private final AnalyticsDailyMapper dailyMapper;
    private final DatabaseClient databaseClient;

    /** Colonne de {@code analytics_daily} alimentée par chaque type d'événement. */
    private static final Map<String, String> COMPTEURS = Map.of(
            AnalyticsEvent.EVENT_CLICK_PHONE, "clicks_phone",
            AnalyticsEvent.EVENT_CLICK_WEBSITE, "clicks_website",
            AnalyticsEvent.EVENT_CLICK_WHATSAPP, "clicks_whatsapp",
            AnalyticsEvent.EVENT_CLICK_EMAIL, "clicks_email",
            AnalyticsEvent.EVENT_CLICK_DIRECTIONS, "clicks_directions",
            AnalyticsEvent.EVENT_FAVORITE, "favorites_added",
            AnalyticsEvent.EVENT_SHARE, "shares");

    @Override
    public Mono<AnalyticsEvent> save(AnalyticsEvent event) {
        return eventRepository.save(eventMapper.toEntity(event))
                .flatMap(saved -> compter(saved).thenReturn(saved))
                .map(eventMapper::toDomain);
    }

    private Mono<Void> compter(AnalyticsEventEntity event) {
        if (AnalyticsEvent.EVENT_VIEW.equals(event.getEventType())) {
            Mono<Void> vue = compterVue(event);
            return AnalyticsEvent.TARGET_POST.equals(event.getTargetType()) ? vue.then(compterLecteur(event)) : vue;
        }
        String colonne = COMPTEURS.get(event.getEventType());
        return colonne == null ? Mono.empty() : databaseClient.sql("""
                        INSERT INTO analytics_daily (target_type, target_id, date, %1$s) VALUES (:type, :cible, CURRENT_DATE, 1)
                        ON CONFLICT (target_type, target_id, date)
                        DO UPDATE SET %1$s = COALESCE(analytics_daily.%1$s, 0) + 1""".formatted(colonne))
                .bind("type", event.getTargetType()).bind("cible", event.getTargetId())
                .then();
    }

    /** Un même visiteur (session, à défaut adresse IP) ne compte qu'une fois par jour dans les vues uniques. */
    private Mono<Void> compterVue(AnalyticsEventEntity event) {
        return databaseClient.sql("""
                        INSERT INTO analytics_daily (target_type, target_id, date, views, unique_views)
                        SELECT :type, :cible, CURRENT_DATE, 1, CASE WHEN EXISTS (
                            SELECT 1 FROM analytics WHERE target_type = :type AND target_id = :cible AND event_type = 'view'
                              AND created_at >= CURRENT_DATE AND id <> :evenement
                              AND COALESCE(session_id, ip_address, '') = :visiteur) THEN 0 ELSE 1 END
                        ON CONFLICT (target_type, target_id, date) DO UPDATE SET
                            views = COALESCE(analytics_daily.views, 0) + 1,
                            unique_views = COALESCE(analytics_daily.unique_views, 0) + EXCLUDED.unique_views""")
                .bind("type", event.getTargetType()).bind("cible", event.getTargetId())
                .bind("evenement", event.getId()).bind("visiteur", visiteur(event))
                .then();
    }

    /** Un article affiche son nombre de lecteurs : chacun n'y compte qu'une fois. */
    private Mono<Void> compterLecteur(AnalyticsEventEntity event) {
        return databaseClient.sql("""
                        UPDATE post SET views_count = COALESCE(views_count, 0) + 1 WHERE id = :cible AND NOT EXISTS (
                            SELECT 1 FROM analytics WHERE target_type = 'post' AND target_id = :cible AND event_type = 'view'
                              AND id <> :evenement AND COALESCE(session_id, ip_address, '') = :visiteur)""")
                .bind("cible", event.getTargetId())
                .bind("evenement", event.getId()).bind("visiteur", visiteur(event))
                .then();
    }

    private static String visiteur(AnalyticsEventEntity event) {
        return Stream.of(event.getSessionId(), event.getIpAddress()).filter(Objects::nonNull).findFirst().orElse("");
    }

    @Override
    public Mono<Void> countSearchAppearances(Collection<UUID> organizationIds) {
        // Lignes toujours prises dans le même ordre : deux recherches simultanées ne peuvent pas se bloquer.
        return databaseClient.sql("""
                        INSERT INTO analytics_daily (target_type, target_id, date, search_appearances)
                        SELECT 'organization', id, CURRENT_DATE, 1 FROM organization WHERE id IN (:ids) ORDER BY id
                        ON CONFLICT (target_type, target_id, date)
                        DO UPDATE SET search_appearances = COALESCE(analytics_daily.search_appearances, 0) + 1""")
                .bind("ids", organizationIds)
                .then();
    }

    @Override
    public Flux<AnalyticsEvent> findByTargetTypeAndTargetId(String targetType, UUID targetId) {
        return eventRepository.findByTargetTypeAndTargetId(targetType, targetId)
                .map(eventMapper::toDomain);
    }

    @Override
    public Flux<AnalyticsEvent> findByTargetTypeAndTargetIdAndCreatedAtBetween(
            String targetType, UUID targetId, Instant start, Instant end) {
        return eventRepository.findByTargetTypeAndTargetIdAndCreatedAtBetween(targetType, targetId, start, end)
                .map(eventMapper::toDomain);
    }

    @Override
    public Mono<Long> countByTargetTypeAndTargetIdAndEventType(
            String targetType, UUID targetId, String eventType) {
        return eventRepository.countByTargetTypeAndTargetIdAndEventType(targetType, targetId, eventType);
    }

    @Override
    public Mono<Long> countByTargetTypeAndTargetIdAndEventTypeAndCreatedAtBetween(
            String targetType, UUID targetId, String eventType, Instant start, Instant end) {
        return eventRepository.countByTargetTypeAndTargetIdAndEventTypeAndCreatedAtBetween(
                targetType, targetId, eventType, start, end);
    }

    @Override
    public Mono<AnalyticsDaily> findDailyByTargetTypeAndTargetIdAndDate(
            String targetType, UUID targetId, LocalDate date) {
        return dailyRepository.findByTargetTypeAndTargetIdAndDate(targetType, targetId, date)
                .map(dailyMapper::toDomain);
    }

    @Override
    public Flux<AnalyticsDaily> findDailyByTargetTypeAndTargetIdBetweenDates(
            String targetType, UUID targetId, LocalDate startDate, LocalDate endDate) {
        return dailyRepository.findByTargetTypeAndTargetIdAndDateBetween(targetType, targetId, startDate, endDate)
                .map(dailyMapper::toDomain);
    }
}
