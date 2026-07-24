package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Agency;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Branch domain/entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface AgencyMapper {

    @Mapping(target = "address", ignore = true)
    @Mapping(target = "contacts", ignore = true)
    @Mapping(target = "openingHours", ignore = true)
    Agency toDomain(AgencyEntity entity);

    AgencyEntity toEntity(Agency domain);
}
