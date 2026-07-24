package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewVote;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for ReviewVote domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ReviewVoteMapper {

    ReviewVote toDomain(ReviewVoteEntity entity);

    ReviewVoteEntity toEntity(ReviewVote domain);
}
