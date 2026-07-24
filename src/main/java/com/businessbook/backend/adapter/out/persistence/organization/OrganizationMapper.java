package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Organization;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for Organization domain/entity conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface OrganizationMapper {

    @org.mapstruct.Mapping(target = "categories", ignore = true)
    @org.mapstruct.Mapping(target = "categoryIds", ignore = true)
    @org.mapstruct.Mapping(target = "contacts", ignore = true)
    Organization toDomain(OrganizationEntity entity);

    OrganizationEntity toEntity(Organization domain);
}
