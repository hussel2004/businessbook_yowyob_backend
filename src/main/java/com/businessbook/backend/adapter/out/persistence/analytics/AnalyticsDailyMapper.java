package com.businessbook.backend.adapter.out.persistence.analytics;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface AnalyticsDailyMapper {
    AnalyticsDailyEntity toEntity(AnalyticsDaily domain);

    AnalyticsDaily toDomain(AnalyticsDailyEntity entity);
}
