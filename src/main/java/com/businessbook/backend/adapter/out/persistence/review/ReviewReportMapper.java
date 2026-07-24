package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewReport;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for ReviewReport domain <-> entity conversion.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ReviewReportMapper {

    ReviewReport toDomain(ReviewReportEntity entity);

    ReviewReportEntity toEntity(ReviewReport domain);
}
