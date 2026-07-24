package com.businessbook.backend.adapter.out.persistence.analytics;

import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface AnalyticsEventMapper {
    AnalyticsEventEntity toEntity(AnalyticsEvent domain);

    AnalyticsEvent toDomain(AnalyticsEventEntity entity);
}
