package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.QuickRating;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for QuickRating domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface QuickRatingMapper {

    QuickRating toDomain(QuickRatingEntity entity);

    QuickRatingEntity toEntity(QuickRating domain);
}
