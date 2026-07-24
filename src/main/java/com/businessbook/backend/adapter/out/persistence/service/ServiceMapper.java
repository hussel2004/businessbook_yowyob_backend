package com.businessbook.backend.adapter.out.persistence.service;

import com.businessbook.backend.domain.service.model.Service;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Service domain model and entity.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = org.mapstruct.ReportingPolicy.IGNORE)
public interface ServiceMapper {

    Service toDomain(ServiceEntity entity);

    @Mapping(target = "isNewEntity", constant = "true")
    ServiceEntity toEntity(Service domain);
}
