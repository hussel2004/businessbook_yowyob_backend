package com.businessbook.backend.adapter.out.persistence.category;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for BusinessCategory domain model and entity.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface BusinessCategoryMapper {

    BusinessCategory toDomain(BusinessCategoryEntity entity);

    BusinessCategoryEntity toEntity(BusinessCategory domain);
}
