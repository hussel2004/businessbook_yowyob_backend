package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.OpeningHours;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for OpeningHours domain/entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface OpeningHoursMapper {

    OpeningHours toDomain(OpeningHoursEntity entity);

    OpeningHoursEntity toEntity(OpeningHours domain);
}
