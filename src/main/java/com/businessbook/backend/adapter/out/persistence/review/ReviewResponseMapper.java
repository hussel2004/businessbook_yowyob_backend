package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewResponse;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for ReviewResponse domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ReviewResponseMapper {

    ReviewResponse toDomain(ReviewResponseEntity entity);

    ReviewResponseEntity toEntity(ReviewResponse domain);
}
