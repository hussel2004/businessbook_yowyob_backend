package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.RatingSummary;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for RatingSummary domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface RatingSummaryMapper {

    RatingSummary toDomain(RatingSummaryEntity entity);

    RatingSummaryEntity toEntity(RatingSummary domain);
}
