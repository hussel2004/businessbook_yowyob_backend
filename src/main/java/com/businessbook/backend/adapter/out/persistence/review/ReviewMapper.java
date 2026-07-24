package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.Review;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Review domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ReviewMapper {

    Review toDomain(ReviewEntity entity);

    @Mapping(target = "newEntity", constant = "true")
    ReviewEntity toEntity(Review domain);
}
