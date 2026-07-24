package com.businessbook.backend.adapter.out.persistence.category;

import com.businessbook.backend.domain.category.model.OrganizationCategory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for OrganizationCategory domain model and entity.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface OrganizationCategoryMapper {

    OrganizationCategory toDomain(OrganizationCategoryEntity entity);

    @Mapping(target = "isNewEntity", constant = "true")
    OrganizationCategoryEntity toEntity(OrganizationCategory domain);
}
