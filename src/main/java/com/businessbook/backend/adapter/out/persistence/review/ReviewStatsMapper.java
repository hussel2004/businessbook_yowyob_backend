package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewStats;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for ReviewStats domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ReviewStatsMapper {

    ReviewStats toDomain(ReviewStatsEntity entity);

    @Mapping(target = "newEntity", constant = "true")
    ReviewStatsEntity toEntity(ReviewStats domain);
}
