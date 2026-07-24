package com.businessbook.backend.adapter.out.persistence.analytics;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.out.AnalyticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AnalyticsPersistenceAdapter implements AnalyticsRepository {

    private final AnalyticsEventR2dbcRepository eventRepository;
    private final AnalyticsDailyR2dbcRepository dailyRepository;
    private final AnalyticsEventMapper eventMapper;
    private final AnalyticsDailyMapper dailyMapper;

    @Override
    public Mono<AnalyticsEvent> save(AnalyticsEvent event) {
        return eventRepository.save(eventMapper.toEntity(event))
                .map(eventMapper::toDomain);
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

    @Override
    public Mono<AnalyticsDaily> saveDaily(AnalyticsDaily daily) {
        return dailyRepository.save(dailyMapper.toEntity(daily))
                .map(dailyMapper::toDomain);
    }

    @Override
    public Mono<AnalyticsDaily> upsertDaily(AnalyticsDaily daily) {
        return dailyRepository.findByTargetTypeAndTargetIdAndDate(
                daily.getTargetType(), daily.getTargetId(), daily.getDate())
                .flatMap(existing -> {
                    existing.setViews((existing.getViews() != null ? existing.getViews() : 0) +
                            (daily.getViews() != null ? daily.getViews() : 0));
                    existing.setUniqueViews((existing.getUniqueViews() != null ? existing.getUniqueViews() : 0) +
                            (daily.getUniqueViews() != null ? daily.getUniqueViews() : 0));
                    existing.setClicksPhone((existing.getClicksPhone() != null ? existing.getClicksPhone() : 0) +
                            (daily.getClicksPhone() != null ? daily.getClicksPhone() : 0));
                    existing.setClicksWebsite((existing.getClicksWebsite() != null ? existing.getClicksWebsite() : 0) +
                            (daily.getClicksWebsite() != null ? daily.getClicksWebsite() : 0));
                    existing.setClicksWhatsapp(
                            (existing.getClicksWhatsapp() != null ? existing.getClicksWhatsapp() : 0) +
                                    (daily.getClicksWhatsapp() != null ? daily.getClicksWhatsapp() : 0));
                    existing.setClicksEmail((existing.getClicksEmail() != null ? existing.getClicksEmail() : 0) +
                            (daily.getClicksEmail() != null ? daily.getClicksEmail() : 0));
                    existing.setClicksDirections(
                            (existing.getClicksDirections() != null ? existing.getClicksDirections() : 0) +
                                    (daily.getClicksDirections() != null ? daily.getClicksDirections() : 0));
                    existing.setSearchAppearances(
                            (existing.getSearchAppearances() != null ? existing.getSearchAppearances() : 0) +
                                    (daily.getSearchAppearances() != null ? daily.getSearchAppearances() : 0));
                    existing.setFavoritesAdded(
                            (existing.getFavoritesAdded() != null ? existing.getFavoritesAdded() : 0) +
                                    (daily.getFavoritesAdded() != null ? daily.getFavoritesAdded() : 0));
                    existing.setShares((existing.getShares() != null ? existing.getShares() : 0) +
                            (daily.getShares() != null ? daily.getShares() : 0));
                    return dailyRepository.save(existing);
                })
                .switchIfEmpty(Mono.defer(() -> {
                    AnalyticsDailyEntity entity = dailyMapper.toEntity(daily);
                    entity.setId(UUID.randomUUID());
                    return dailyRepository.save(entity);
                }))
                .map(dailyMapper::toDomain);
    }
}
